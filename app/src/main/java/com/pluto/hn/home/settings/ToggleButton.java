package com.pluto.hn.home.settings;

import android.content.Context;
import android.util.AttributeSet;
import android.view.Gravity;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.widget.AppCompatToggleButton;
import androidx.core.content.res.ResourcesCompat;

import com.pluto.hn.home.R;

public class ToggleButton extends AppCompatToggleButton implements View.OnClickListener {

    public interface OnSelectionChangedListener {
        void onChanged(ToggleButton button, boolean selected);
    }
    private OnSelectionChangedListener selectionChangedListener;
    public void setOnSelectionChangedListener(OnSelectionChangedListener listener) {
        selectionChangedListener = listener;
    }

    public ToggleButton(@NonNull Context context) {
        this(context, null);
    }

    public ToggleButton(@NonNull Context context, @Nullable AttributeSet attrs) {
        this(context, attrs, 0);
    }

    public ToggleButton(@NonNull Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        setGravity(Gravity.CENTER);
        setOnClickListener(this);
    }

    @Override
    public void setSelected(boolean selected) {
        super.setSelected(selected);
        if(selected)
            setTextColor(ResourcesCompat.getColor(getResources(), R.color.light_green, null));
        else
            setTextColor(ResourcesCompat.getColor(getResources(), R.color.surface_dark, null));
    }

    @Override
    public void onClick(View v) {
        setSelected(true); // always true
        if(selectionChangedListener != null) {
            selectionChangedListener.onChanged(this, isSelected());
        }
    }
}
