package com.icl.codelabs_c.presentation.ui;

import android.content.Context;
import android.graphics.PorterDuff;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

public final class IconMenuAdapter extends BaseAdapter {

    public static final class MenuItem {
        public static final int DEFAULT_TEXT_COLOR = 0xFFF0F4F8;

        public final int iconRes;
        public final String label;
        public final int iconTint;
        public final int textColor;

        public MenuItem(int iconRes, String label, int iconTint) {
            this(iconRes, label, iconTint, DEFAULT_TEXT_COLOR);
        }

        public MenuItem(int iconRes, String label, int iconTint, int textColor) {
            this.iconRes = iconRes;
            this.label = label;
            this.iconTint = iconTint;
            this.textColor = textColor;
        }
    }

    private static final class ViewHolder {
        final ImageView iconView;
        final TextView labelView;

        ViewHolder(ImageView iconView, TextView labelView) {
            this.iconView = iconView;
            this.labelView = labelView;
        }
    }

    private final Context context;
    private final MenuItem[] items;

    public IconMenuAdapter(Context context, MenuItem[] items) {
        this.context = context;
        this.items = items == null ? new MenuItem[0] : items;
    }

    @Override
    public int getCount() {
        return items.length;
    }

    @Override
    public MenuItem getItem(int position) {
        return items[position];
    }

    @Override
    public long getItemId(int position) {
        return position;
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        LinearLayout row;
        ViewHolder holder;
        if (convertView instanceof LinearLayout && convertView.getTag() instanceof ViewHolder) {
            row = (LinearLayout) convertView;
            holder = (ViewHolder) convertView.getTag();
        } else {
            row = new LinearLayout(context);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            int padH = UiFactory.dp(context, 20);
            int padV = UiFactory.dp(context, 13);
            row.setPadding(padH, padV, padH, padV);

            ImageView iconView = new ImageView(context);
            iconView.setScaleType(ImageView.ScaleType.FIT_CENTER);
            int iconSize = UiFactory.dp(context, 20);
            LinearLayout.LayoutParams iconLp = new LinearLayout.LayoutParams(iconSize, iconSize);
            iconLp.rightMargin = UiFactory.dp(context, 16);
            row.addView(iconView, iconLp);

            TextView labelView = new TextView(context);
            labelView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f);
            labelView.setSingleLine(true);
            labelView.setEllipsize(TextUtils.TruncateAt.END);
            row.addView(labelView, UiFactory.weightedHorizontal(1.0f));

            holder = new ViewHolder(iconView, labelView);
            row.setTag(holder);
        }

        MenuItem item = items[position];
        holder.iconView.setImageResource(item.iconRes);
        holder.iconView.setColorFilter(item.iconTint, PorterDuff.Mode.SRC_IN);
        holder.labelView.setText(item.label);
        holder.labelView.setTextColor(item.textColor);
        return row;
    }
}
