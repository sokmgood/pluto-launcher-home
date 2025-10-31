/*
 * Copyright (c) 2022-2024 PLUTO.CO,LTD. All rights reserved.
 *
 * This source code is protected by Republic of Korea and International copyright laws.
 * Reproduction and distribution of the source code without written permission of
 * the person who wro is prohibited.
 *
 * 본 소스는 대한민국 저작권 법에 의해 보호를 받는 저작물 이므로
 * 저작권자의 허락 없이 무단 전재와 무단 복제를 엄금 합니다.
 *
 */
package com.pluto.hn.home.commonlib.helper;

import android.content.Context;
import android.graphics.Bitmap;
import android.util.Log;
import android.util.LruCache;

import com.android.volley.Cache;
import com.android.volley.Network;
import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.toolbox.ImageLoader;
import com.android.volley.toolbox.Volley;

public class SingletonRequestQueue {

    public static final int CONNECTION_TIMEOUT = 5000;

    private static SingletonRequestQueue hInstance;
    private RequestQueue requestQueue;
    private ImageLoader imageLoader;
    private static Context hContext;

    private SingletonRequestQueue(Context context) {
        hContext = context;
        requestQueue = getRequestQueue();

        Cache cache = new com.android.volley.toolbox.NoCache(); // ✅ 캐시 완전 우회
        Network network = new com.android.volley.toolbox.BasicNetwork(new com.android.volley.toolbox.HurlStack());
        requestQueue = new RequestQueue(cache, network);
//        requestQueue.addRequestEventListener((req, ev) -> {
//            Log.i("VolleyQueue", "EV=" + ev + " url=" + req.getUrl()
//                    + " tag=" + req.getTag()
//                    + " rqHash=" + System.identityHashCode(requestQueue));
//        });
        requestQueue.start();

//        requestQueue.addRequestEventListener((request, event) -> {
//            if (event == RequestQueue.RequestEvent.REQUEST_FINISHED) {
//                Log.d("VolleyQueue",
//                        "finished url=" + request.getUrl() +
//                                " tag=" + request.getTag() +
//                                " rqHash=" + System.identityHashCode(requestQueue));
//            } else if (event == RequestQueue.RequestEvent.REQUEST_QUEUED) {
//                Log.d("VolleyQueue",
//                        "queued url=" + request.getUrl() +
//                                " tag=" + request.getTag());
//            } else if (event == RequestQueue.RequestEvent.REQUEST_CACHE_LOOKUP_STARTED) {
//                Log.d("VolleyQueue",
//                        "cache lookup started: " + request.getUrl());
//            }
//        });


        imageLoader = new ImageLoader(requestQueue,
            new ImageLoader.ImageCache() {
                private final LruCache<String, Bitmap>
                        cache = new LruCache<String, Bitmap>(20);

                @Override
                public Bitmap getBitmap(String url) {
                    return cache.get(url);
                }

                @Override
                public void putBitmap(String url, Bitmap bitmap) {
                    cache.put(url, bitmap);
                }
        });

    }

    public static synchronized SingletonRequestQueue getInstance(Context context) {
        if (hInstance == null) {
            hInstance = new SingletonRequestQueue(context);
        }
        return hInstance;
    }

    public RequestQueue getRequestQueue() {
        if (requestQueue == null) {
            // getApplicationContext() is key, it keeps you from leaking the
            // Activity or BroadcastReceiver if someone passes one in.
            requestQueue = Volley.newRequestQueue(hContext.getApplicationContext());
        }
        return requestQueue;
    }

    public <T> void addToRequestQueue(Request<T> req) {

        req.setShouldCache(false);
        getRequestQueue().add(req);
//        Log.i("VolleyQueue", "ENQUEUE url=" + req.getUrl() +
//                " tag=" + req.getTag() +
//                " rqHash=" + System.identityHashCode(getRequestQueue()));
    }

    public void removeRequest(String tag) {
        if(requestQueue != null) {
            requestQueue.cancelAll(tag);
        }
    }

    public ImageLoader getImageLoader() {
        return imageLoader;
    }
}
