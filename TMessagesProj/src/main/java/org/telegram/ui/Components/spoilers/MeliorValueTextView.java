package org.telegram.ui.Components.spoilers;

import android.content.Context;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.TextUtils;
import android.view.accessibility.AccessibilityNodeInfo;

import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.TextStyleSpan;

public final class MeliorValueTextView extends SpoilersTextView {
    public static final String MASK = "••••";
    private boolean protectedValue;

    public MeliorValueTextView(Context context, Theme.ResourcesProvider resourcesProvider) {
        super(context, resourcesProvider);
    }

    public void setProtectedValue(CharSequence value, boolean protect) {
        protectedValue = protect && !TextUtils.isEmpty(value);
        if (!protectedValue) {
            setText(value);
            return;
        }
        SpannableString text = new SpannableString(value.toString());
        TextStyleSpan.TextStyleRun style = new TextStyleSpan.TextStyleRun();
        style.flags = TextStyleSpan.FLAG_STYLE_SPOILER;
        text.setSpan(new TextStyleSpan(style), 0, text.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        setText(text);
    }

    public boolean revealIfHidden() {
        if (!protectedValue || isSpoilerRevealed()) return false;
        reveal();
        return true;
    }

    @Override
    public void onInitializeAccessibilityNodeInfo(AccessibilityNodeInfo info) {
        super.onInitializeAccessibilityNodeInfo(info);
        if (protectedValue && !isSpoilerRevealed()) {
            info.setText(MASK);
        }
    }
}
