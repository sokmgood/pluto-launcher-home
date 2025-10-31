package com.pluto.hn.home.settings;

import android.content.Context;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.widget.AppCompatImageButton;

import com.pluto.hn.home.R;

public class SwitchButton extends AppCompatImageButton implements View.OnClickListener{

    public interface OnCheckedStatusChanged {
        void onChanged(SwitchButton button, boolean checked);
    }
    private OnCheckedStatusChanged checkedStatusChangedListener;

    public void setOnCheckedStatusChangedListener(OnCheckedStatusChanged listener) {
        checkedStatusChangedListener = listener;
    }

    public SwitchButton(@NonNull Context context) {
        this(context, null);
    }

    public SwitchButton(@NonNull Context context, @Nullable AttributeSet attrs) {
        this(context, attrs, 0);
    }

    public SwitchButton(@NonNull Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        setBackgroundResource(R.drawable.off); // default off
        setOnClickListener(this);
    }

    @Override
    public void setActivated(boolean activated) {
        super.setActivated(activated);
        if(activated) {
            setBackgroundResource(R.drawable.on);
        } else {
            setBackgroundResource(R.drawable.off);
        }
    }

    public void setChecked(boolean checked) {
        setActivated(checked);
    }

    public boolean isChecked() {
        return isActivated();
    }

    @Override
    public void onClick(View v) {
        setActivated(!isActivated());
        if(checkedStatusChangedListener != null) {
            checkedStatusChangedListener.onChanged(this, isActivated());
        }
    }
}
