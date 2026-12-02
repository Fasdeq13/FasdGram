package com.exteragram.messenger.ai;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.ScrollView;
import android.widget.TextView;
import android.text.TextUtils;

import com.exteragram.messenger.ai.data.Role;
import com.exteragram.messenger.ai.data.Service;
import com.exteragram.messenger.ai.network.Client;
import com.exteragram.messenger.ai.ui.AiResponseAlert;

import org.telegram.messenger.LocaleController;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import okhttp3.HttpUrl;

import static org.telegram.messenger.AndroidUtilities.dp;

public final class ChatBrief {
    private static final int MAX_MESSAGES = 32;
    private static final int MAX_MESSAGE_CHARS = 800;
    private static final int MAX_TOTAL_CHARS = 12000;

    private ChatBrief() {}

    private static HttpUrl endpoint(Service service) {
        if (service.isOnDevice() || TextUtils.isEmpty(service.getKey()) || service.getUrl() == null) return null;
        HttpUrl url = HttpUrl.parse(service.getUrl());
        return url != null && url.isHttps() && url.username().isEmpty() && url.password().isEmpty() ? url : null;
    }

    public static boolean isAvailable() {
        return endpoint(AiController.getInstance().getSelected()) != null;
    }

    public static void show(BaseFragment fragment, List<MessageObject> messages, long dialogId) {
        Context context = fragment.getContext();
        Service selected = AiController.getInstance().getSelected();
        HttpUrl url = endpoint(selected);
        if (context == null || url == null) return;
        Service service = new Service(selected.getId(), selected.getUrl(), selected.getModel(),
                selected.getKey(), selected.isReasoningEnabled());

        List<MessageObject> recent = new ArrayList<>();
        for (MessageObject item : messages) {
            if (item == null || item.getDialogId() != dialogId || item.getId() <= 0
                    || item.type != MessageObject.TYPE_TEXT || item.messageOwner == null
                    || item.messageOwner.noforwards || item.messageOwner.action != null
                    || TextUtils.isEmpty(item.messageOwner.message)) continue;
            recent.add(item);
        }
        recent.sort((a, b) -> {
            int date = Integer.compare(b.messageOwner.date, a.messageOwner.date);
            return date == 0 ? Integer.compare(b.getId(), a.getId()) : date;
        });

        List<String> content = new ArrayList<>();
        int length = 0;
        for (MessageObject item : recent) {
            String text = item.messageOwner.message.trim();
            if (text.isEmpty()) continue;
            int end = Math.min(MAX_MESSAGE_CHARS, text.length());
            if (Character.isHighSurrogate(text.charAt(end - 1))) end--;
            if (end == 0) continue;
            if (length + end > MAX_TOTAL_CHARS || content.size() == MAX_MESSAGES) break;
            content.add(text.substring(0, end));
            length += end;
        }

        AlertDialog.Builder review = new AlertDialog.Builder(context, fragment.getResourceProvider())
                .setTitle(LocaleController.getString(R.string.FasdChatBrief));
        if (content.isEmpty()) {
            fragment.showDialog(review.setMessage(LocaleController.getString(R.string.FasdChatBriefEmpty))
                    .setPositiveButton(LocaleController.getString(R.string.OK), null).create());
            return;
        }
        Collections.reverse(content);
        showReview(fragment, context, review, content, service, url.host());
    }

    private static void showReview(BaseFragment fragment, Context context, AlertDialog.Builder review,
                                   List<String> content, Service service, String host) {
        Theme.ResourcesProvider resources = fragment.getResourceProvider();
        int textColor = Theme.getColor(Theme.key_dialogTextBlack, resources);
        int secondaryColor = Theme.getColor(Theme.key_windowBackgroundWhiteGrayText, resources);
        int accent = Theme.getColor(Theme.key_dialogButton, resources);
        LinearLayout layout = new LinearLayout(context);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPaddingRelative(dp(24), dp(6), dp(24), 0);

        TextView privacy = new TextView(context);
        privacy.setTextColor(textColor);
        privacy.setTextSize(15);
        layout.addView(privacy);

        RadioGroup counts = new RadioGroup(context);
        counts.setOrientation(RadioGroup.HORIZONTAL);
        ColorStateList indicator = new ColorStateList(
                new int[][] { { android.R.attr.state_checked }, {} },
                new int[] { accent, secondaryColor });
        int first = Math.min(10, content.size());
        for (int count : new int[] { first, 20, content.size() }) {
            if (count > content.size() || counts.findViewWithTag(count) != null) continue;
            RadioButton button = new RadioButton(context);
            button.setId(View.generateViewId());
            button.setTag(count);
            button.setText(String.valueOf(count));
            button.setContentDescription(LocaleController.formatString(R.string.FasdChatBriefCount, count));
            button.setTextColor(textColor);
            button.setButtonTintList(indicator);
            button.setMinHeight(dp(48));
            counts.addView(button, new RadioGroup.LayoutParams(0, -2, 1));
        }
        layout.addView(counts);

        TextView heading = new TextView(context);
        heading.setText(LocaleController.getString(R.string.FasdChatBriefPreview));
        heading.setTextColor(textColor);
        heading.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        heading.setTextSize(14);
        layout.addView(heading);

        TextView preview = new TextView(context);
        preview.setTextColor(textColor);
        preview.setTextSize(14);
        preview.setPadding(0, dp(8), 0, dp(8));
        ScrollView scroll = new ScrollView(context);
        scroll.addView(preview);
        layout.addView(scroll, new LinearLayout.LayoutParams(-1, dp(126)));

        counts.setOnCheckedChangeListener((group, id) -> {
            View button = group.findViewById(id);
            if (button == null) return;
            int count = (Integer) button.getTag();
            privacy.setText(LocaleController.formatString(R.string.FasdChatBriefPrivacy, count) + "\n" + host);
            preview.setText(TextUtils.join("\n\n", content.subList(content.size() - count, content.size())));
            scroll.scrollTo(0, 0);
        });
        counts.check(counts.getChildAt(0).getId());

        review.setView(layout)
                .setPositiveButton(LocaleController.getString(R.string.FasdSendToAi), (dialog, which) -> {
                    String prompt = LocaleController.getString(R.string.FasdChatBriefPrompt);
                    Client client = new Client.Builder().serviceOverride(service)
                            .roleOverride(new Role("FasdGram", prompt)).build();
                    AiResponseAlert.showAlert(fragment, client, preview.getText().toString(), false, false, null, null, null);
                })
                .setNegativeButton(LocaleController.getString(R.string.Cancel), null);
        fragment.showDialog(review.create());
    }
}
