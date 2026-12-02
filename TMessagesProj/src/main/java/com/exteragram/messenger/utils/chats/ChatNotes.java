package com.exteragram.messenger.utils.chats;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.text.InputFilter;
import android.text.InputType;
import android.util.AtomicFile;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.R;
import org.telegram.messenger.Utilities;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.EditTextBoldCursor;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.LocaleController.getString;

public final class ChatNotes {
    private static final int MAX_CHARS = 6000;

    private ChatNotes() {}

    public static void show(BaseFragment fragment, long accountId, long dialogId, long topicId) {
        show(fragment, accountId, dialogId, topicId, null);
    }

    public static void show(BaseFragment fragment, long accountId, long dialogId, long topicId, String excerpt) {
        Context context = fragment.getContext();
        if (context == null || accountId == 0 || dialogId == 0) return;

        AtomicFile note = new AtomicFile(new File(context.getNoBackupFilesDir(),
                "chat-notes/" + accountId + "/" + dialogId + "_" + topicId));
        Utilities.globalQueue.postRunnable(() -> {
            String content;
            try {
                content = new String(note.readFully(), StandardCharsets.UTF_8);
            } catch (FileNotFoundException e) {
                content = "";
            } catch (IOException e) {
                AndroidUtilities.runOnUIThread(() -> showError(fragment, R.string.FasdChatNotesReadError));
                return;
            }
            String saved = content;
            AndroidUtilities.runOnUIThread(() -> {
                if (!fragment.isFinished && !fragment.isPaused()) showEditor(fragment, note, saved, excerpt);
            });
        });
    }

    private static void showEditor(BaseFragment fragment, AtomicFile note, String saved, String excerpt) {
        Context context = fragment.getContext();
        if (context == null) return;
        Theme.ResourcesProvider resources = fragment.getResourceProvider();
        LinearLayout content = new LinearLayout(context);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPaddingRelative(dp(24), dp(6), dp(24), dp(8));

        TextView info = new TextView(context);
        info.setText(getString(R.string.FasdChatNotesInfo));
        info.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText, resources));
        info.setTextSize(14);
        content.addView(info);

        EditTextBoldCursor input = new EditTextBoldCursor(context);
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE
                | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        input.setTypeface(Typeface.DEFAULT);
        input.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText, resources));
        input.setHintTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteHintText, resources));
        input.setCursorColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlueText, resources));
        input.setTextSize(16);
        input.setBackgroundColor(Color.TRANSPARENT);
        input.setGravity(Gravity.TOP | (LocaleController.isRTL ? Gravity.RIGHT : Gravity.LEFT));
        input.setMinLines(4);
        input.setMaxLines(8);
        input.setFilters(new InputFilter[] { new InputFilter.LengthFilter(MAX_CHARS) });
        input.setPadding(0, dp(12), 0, dp(8));
        input.setHint(getString(R.string.FasdChatNotesHint));
        String draft = saved;
        if (excerpt != null && !excerpt.trim().isEmpty()) {
            String prefix = saved.isEmpty() ? "" : saved + "\n\n";
            if (prefix.length() < MAX_CHARS) {
                String text = excerpt.trim();
                int end = Math.min(text.length(), MAX_CHARS - prefix.length());
                if (end < text.length() && Character.isHighSurrogate(text.charAt(end - 1))) end--;
                if (end > 0) draft = prefix + text.substring(0, end);
            }
        }
        input.setText(draft);
        input.setSelection(input.length());
        content.addView(input, new LinearLayout.LayoutParams(-1, -2));

        AlertDialog dialog = new AlertDialog.Builder(context, resources)
                .setTitle(getString(R.string.FasdChatNotes))
                .setView(content)
                .setPositiveButton(getString(R.string.Save), null)
                .setNegativeButton(getString(R.string.Cancel), null)
                .create();
        if (fragment.showDialog(dialog) == null) return;
        dialog.setFocusable(true);
        dialog.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
                | WindowManager.LayoutParams.SOFT_INPUT_STATE_UNCHANGED);
        View save = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
        if (save == null) return;
        save.setOnClickListener(v -> {
            String text = input.getText().toString();
            if (text.equals(saved)) {
                dialog.dismiss();
                return;
            }
            save.setEnabled(false);
            Utilities.globalQueue.postRunnable(() -> {
                boolean success;
                try {
                    write(note, text.trim().isEmpty() ? "" : text);
                    success = true;
                } catch (IOException e) {
                    success = false;
                }
                boolean written = success;
                AndroidUtilities.runOnUIThread(() -> {
                    if (!dialog.isShowing()) return;
                    if (written) {
                        AndroidUtilities.hideKeyboard(input);
                        dialog.dismiss();
                    } else {
                        input.setError(getString(R.string.FasdChatNotesWriteError));
                        save.setEnabled(true);
                    }
                });
            });
        });
    }

    private static void write(AtomicFile note, String text) throws IOException {
        if (text.isEmpty()) {
            note.delete();
            if (note.getBaseFile().exists()) throw new IOException();
            return;
        }
        FileOutputStream output = note.startWrite();
        try {
            output.write(text.getBytes(StandardCharsets.UTF_8));
            note.finishWrite(output);
        } catch (IOException e) {
            note.failWrite(output);
            throw e;
        }
    }

    private static void showError(BaseFragment fragment, int text) {
        Context context = fragment.getContext();
        if (context == null || fragment.isFinished || fragment.isPaused()) return;
        fragment.showDialog(new AlertDialog.Builder(context, fragment.getResourceProvider())
                .setMessage(getString(text))
                .setPositiveButton(getString(R.string.OK), null)
                .create());
    }
}
