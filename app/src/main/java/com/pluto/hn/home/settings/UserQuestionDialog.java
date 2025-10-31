package com.pluto.hn.home.settings;

import android.app.Dialog;
import android.content.DialogInterface;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;

import androidx.annotation.NonNull;
import androidx.fragment.app.DialogFragment;
import androidx.fragment.app.Fragment;

import com.pluto.hn.home.R;
import com.pluto.hn.home.databinding.FragmentUserNotifyDialogBinding;
import com.pluto.hn.home.databinding.FragmentUserQuestionDialogBinding;

/**
 * A simple {@link Fragment} subclass.
 * Use the {@link UserQuestionDialog#newInstance} factory method to
 * create an instance of this fragment.
 */
public class UserQuestionDialog extends DialogFragment implements
        DialogInterface.OnDismissListener, Handler.Callback {

    private final Handler handler = new Handler(Looper.getMainLooper(), this);
    private final static int MSG_DISMISS_DIALOG = 10;

    private FragmentUserQuestionDialogBinding binding;
    public interface OnDialogDismissListener {
        void onResult(String result);
    }
    private OnDialogDismissListener dialogDismissListener;
    public void setOnDialogDismissListener(OnDialogDismissListener listener) {
        dialogDismissListener = listener;
    }
    private String result = "none";

    public UserQuestionDialog() {
        // Required empty public constructor
    }

    public static UserQuestionDialog build(String message, String cancel, String okay,
                                           OnDialogDismissListener listener) {
        UserQuestionDialog dialog = UserQuestionDialog.newInstance(message, cancel, okay);
        dialog.setOnDialogDismissListener(listener);
        return dialog;
    }

    public static UserQuestionDialog newInstance(String message, String cancel, String okay) {
        UserQuestionDialog dialog = new UserQuestionDialog();
        Bundle bundle = new Bundle();
        bundle.putString("message", message);
        bundle.putString("cancel", cancel);
        bundle.putString("okay", okay);
        dialog.setArguments(bundle);
        return dialog;
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        // Inflate the layout for this fragment
        binding = FragmentUserQuestionDialogBinding.inflate(inflater, container, true);
        if(getArguments() != null) {
            String message = getArguments().getString("message");
            String cancel = getArguments().getString("cancel");
            String okay = getArguments().getString("okay");
            binding.messageText.setText(message);
            binding.cancelButton.setText(cancel);
            binding.okayButton.setText(okay);
            binding.cancelButton.setOnClickListener( v -> {
                result = "cancel";
                handler.removeCallbacksAndMessages(null);
                dismiss();
            });
            binding.okayButton.setOnClickListener( v -> {
                result = "okay";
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
    public void onDestroyView() {
        handler.removeCallbacksAndMessages(null);
        if(dialogDismissListener != null) {
            dialogDismissListener.onResult(result);
        }
        super.onDestroyView();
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
        handler.sendEmptyMessageDelayed(MSG_DISMISS_DIALOG, 5000);
    }
}