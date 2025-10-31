package com.pluto.hn.home.settings;

import android.app.Dialog;
import android.content.DialogInterface;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.fragment.app.DialogFragment;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;

import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;

import com.pluto.hn.home.R;
import com.pluto.hn.home.databinding.FragmentUserNotifyDialogBinding;
import com.pluto.hn.home.databinding.LayoutPlutoCommonDialogBinding;

/**
 * A simple {@link Fragment} subclass.
 * Use the {@link UserNotifyDialog#newInstance} factory method to
 * create an instance of this fragment.
 */
public class UserNotifyDialog extends DialogFragment implements
        DialogInterface.OnDismissListener, Handler.Callback {

    private final Handler handler = new Handler(Looper.getMainLooper(), this);
    private final static int MSG_DISMISS_DIALOG = 10;

    private FragmentUserNotifyDialogBinding binding;

    public UserNotifyDialog() {
        // Required empty public constructor
    }

    public static UserNotifyDialog newInstance(String message) {
        UserNotifyDialog dialog = new UserNotifyDialog();
        Bundle bundle = new Bundle();
        bundle.putString("message", message);
        dialog.setArguments(bundle);
        return dialog;
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        // Inflate the layout for this fragment
        binding = FragmentUserNotifyDialogBinding.inflate(inflater, container, true);
        if(getArguments() != null) {
            String message = getArguments().getString("message");
            binding.messageText.setText(message);
            binding.closeButton.setOnClickListener( v -> {
                handler.removeCallbacksAndMessages(null);
                dismiss();
            });
        }
        return binding.getRoot();
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(Bundle savedInstanceState) {
        // The only reason you might override this method when using onCreateView() is
        // to modify any dialog characteristics. For example, the dialog includes a
        // title by default, but your custom layout might not need it. So here you can
        // remove the dialog title, but you must call the superclass to get the Dialog.
        Dialog dialog = super.onCreateDialog(savedInstanceState);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setCancelable(false);
        setStyle(STYLE_NO_FRAME, R.style.Europa_Fragment_CommonDialog);
        return dialog;
    }

    @Override
    public void onResume() {
        super.onResume();
        // 반드시 Resume 안에서 실행해야 한다.
        if(getDialog() != null  && getDialog().getWindow() != null)
            getDialog().getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));

        refreshDismissMessage();
    }

    @Override
    public boolean handleMessage(@NonNull Message msg) {
        if(msg.what == MSG_DISMISS_DIALOG) {
            dismiss();
        }
        return false;
    }

    private void refreshDismissMessage() {
        handler.removeCallbacksAndMessages(null);
        handler.sendEmptyMessageDelayed(MSG_DISMISS_DIALOG, 10000);
    }

    public static void showOnce(FragmentManager fm, String message) {
        Fragment prev = fm.findFragmentByTag("UserNotifyDialog");
        if (prev != null && prev instanceof DialogFragment) {
            ((DialogFragment) prev).dismissAllowingStateLoss();
        }
        UserNotifyDialog.newInstance(message)
                .show(fm, "UserNotifyDialog");
    }
}