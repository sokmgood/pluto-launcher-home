package com.pluto.hn.home.commonlib.helper;

import android.content.Context;
import android.os.SystemClock;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import com.android.volley.DefaultRetryPolicy;
import com.android.volley.NetworkResponse;
import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.VolleyError;
import com.android.volley.toolbox.JsonObjectRequest;
import com.android.volley.toolbox.RequestFuture;
import com.android.volley.toolbox.Volley;
import com.google.common.reflect.TypeToken;
import com.google.gson.Gson;
import com.pluto.hn.home.db.Database;
import com.pluto.hn.home.db.PendingRequest;
import com.pluto.hn.home.db.PendingRequestDao;

import org.json.JSONObject;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

public class PendingRequestWorker extends Worker {
    private static final String TAG = "PendingRequestWorker";

    private final PendingRequestDao dao;
    private final RequestQueue queue;
    private final Gson gson = new Gson();

    public PendingRequestWorker(@NonNull Context ctx, @NonNull WorkerParameters params) {
        super(ctx, params);
        dao = (PendingRequestDao) Database.getInstance().getPendingRequestDao();
        queue = Volley.newRequestQueue(ctx.getApplicationContext());
        Log.i(TAG, "[init] RequestQueue created. ctx=" + ctx.getApplicationContext().getClass().getSimpleName());
    }

    @NonNull
    @Override
    public Result doWork() {
        long t0 = SystemClock.elapsedRealtime();
        Log.i(TAG, "===== doWork() START =====");

        List<PendingRequest> batch = dao.fetchBatch(20);
        Log.i(TAG, "[batch] fetched=" + batch.size());

        if (batch.isEmpty()) {
            Log.i(TAG, "No pending requests. EXIT success.");
            return Result.success();
        }

        for (PendingRequest pr : batch) {
            long st = SystemClock.elapsedRealtime();
            Log.i(TAG, mark(pr, "BEGIN sendOne"));

            boolean ok = sendOne(pr);

            long dur = SystemClock.elapsedRealtime() - st;
            if (ok) {
                dao.delete(pr.id);
                Log.i(TAG, mark(pr, "SUCCESS -> deleted. durationMs=" + dur));
            } else {
                dao.bumpTryCount(pr.id);
                int nextTryCount = pr.tryCount + 1;
                boolean giveUp = (nextTryCount >= pr.maxRetries);
                Log.w(TAG, mark(pr, "FAILED -> tryCount++ -> " + nextTryCount + "/" + pr.maxRetries +
                        ", will" + (giveUp ? " DROP" : " RETRY") + ". durationMs=" + dur));
                if (giveUp) {
                    dao.delete(pr.id);
                    Log.w(TAG, mark(pr, "GIVE-UP -> deleted after reaching maxRetries."));
                }
            }
        }

        boolean hasMore = !dao.fetchBatch(1).isEmpty();
        Log.i(TAG, "[post] hasMore=" + hasMore);
        if (hasMore) {
            WorkScheduler.enqueueNowOrWhenConnected();
            Log.i(TAG, "[post] re-enqueued Work for remaining items.");
        }

        long took = SystemClock.elapsedRealtime() - t0;
        Log.i(TAG, "===== doWork() END. tookMs=" + took + " =====");
        return Result.success();
    }

    private boolean sendOne(PendingRequest pr) {
        long st = SystemClock.elapsedRealtime();
        try {
            Map<String, String> headers = gson.fromJson(
                    pr.headersJson, new TypeToken<Map<String, String>>() {}.getType());
            JSONObject body = pr.bodyJson != null ? new JSONObject(pr.bodyJson) : null;

            // 민감 정보 로그 금지 — 필요 시 마스킹해서 참고용으로만 출력
            Log.d(TAG, mark(pr, "prepare request; body=" + safeSnippet(pr.bodyJson)));

            RequestFuture<JSONObject> future = RequestFuture.newFuture();
            int method = methodFromString(pr.method);
            JsonObjectRequest req = new JsonObjectRequest(method, pr.url, body, future, future) {
                @Override public Map<String, String> getHeaders() {
                    return headers != null ? headers : Collections.emptyMap();
                }
            };
            req.setRetryPolicy(new DefaultRetryPolicy(8000, 0, 1f));
            queue.add(req);

            JSONObject resp = future.get(15, TimeUnit.SECONDS);
            long dur = SystemClock.elapsedRealtime() - st;
            Log.i(TAG, mark(pr, "HTTP 2xx OK; durationMs=" + dur + "; resp=" + safeSnippet(resp != null ? resp.toString() : "null")));
            return true;
        } catch (Exception e) {
            long dur = SystemClock.elapsedRealtime() - st;

            // 상세 구분: VolleyError + status code
            VolleyError ve = rootVolleyError(e);
            if (ve != null) {
                NetworkResponse nr = ve.networkResponse;
                if (nr != null) {
                    int sc = nr.statusCode;
                    String bodySnippet = safeSnippet(nr.data != null ? new String(nr.data) : "null");
                    if (sc >= 400 && sc < 500) {
                        Log.w(TAG, mark(pr, "HTTP " + sc + " (client error). " +
                                "durationMs=" + dur + "; resp=" + bodySnippet));
                        // 정책: 4xx라도 재시도 가치가 있는 408/429/499 등 일부는 유지할 수도 있음.
                        // 현재는 상위 doWork에서 tryCount++ 후 maxRetries 로 제어.
                    } else if (sc >= 500) {
                        Log.w(TAG, mark(pr, "HTTP " + sc + " (server error). " +
                                "durationMs=" + dur + "; resp=" + bodySnippet));
                    } else {
                        Log.w(TAG, mark(pr, "HTTP " + sc + " (other). durationMs=" + dur + "; resp=" + bodySnippet));
                    }
                } else {
                    Log.w(TAG, mark(pr, "VolleyError w/o NetworkResponse (network/offline/timeout). durationMs=" + dur
                            + "; cause=" + ve.getClass().getSimpleName() + ": " + ve.getMessage()));
                }
            } else {
                Log.w(TAG, mark(pr, "Exception: " + e.getClass().getSimpleName() + ": " + e.getMessage()
                        + "; durationMs=" + dur));
            }
            return false;
        }
    }

    private static VolleyError rootVolleyError(Throwable t) {
        // future.get() -> ExecutionException -> cause 가 VolleyError 인 경우가 많음
        while (t != null) {
            if (t instanceof VolleyError) return (VolleyError) t;
            t = t.getCause();
        }
        return null;
    }

    private String safeSnippet(String s) {
        if (s == null) return "null";
        // 민감정보 노출 방지: 길이 제한
        int max = 256;
        String cut = s.length() > max ? s.substring(0, max) + "…(truncated)" : s;
        // 액세스 토큰/비밀번호 등 키워드는 마스킹 권장(예: "Authorization": "Bearer ****")
        return cut.replaceAll("(?i)(\"authorization\"\\s*:\\s*\")([^\"]+)(\")", "$1***$3");
    }

    private String mark(PendingRequest pr, String msg) {
        // 한 줄에 핵심 메타를 담아 grep하기 쉽게 구성
        return "[id=" + pr.id +
                " method=" + pr.method +
                " url=" + safeUrl(pr.url) +
                " try=" + pr.tryCount + "/" + pr.maxRetries + "] " + msg;
    }

    private String safeUrl(String url) {
        // 쿼리 토큰류 마스킹
        if (url == null) return "null";
        return url.replaceAll("([?&]token=)[^&]+", "$1***");
    }

    private int methodFromString(String m) {
        if ("GET".equalsIgnoreCase(m)) return Request.Method.GET;
        if ("POST".equalsIgnoreCase(m)) return Request.Method.POST;
        if ("PUT".equalsIgnoreCase(m)) return Request.Method.PUT;
        if ("DELETE".equalsIgnoreCase(m)) return Request.Method.DELETE;
        if ("PATCH".equalsIgnoreCase(m)) return Request.Method.PATCH;
        return Request.Method.POST;
    }
}
