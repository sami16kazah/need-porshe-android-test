package io.github.sami16kazah.openunleashed;

import android.app.Activity;
import android.content.Intent;
import android.database.Cursor;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.provider.DocumentsContract;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;

/**
 * First-start screen. The original game data is not part of the APK: the player picks the folder of
 * their own installed "Need for Speed: Porsche Unleashed" (the one holding GameData and FEData) and
 * the two folders are copied to Android/data/io.github.sami16kazah.openunleashed/files/game.
 */
public class SetupActivity extends Activity {
    private static final int PICK_FOLDER = 1;
    private static final String[] NEEDED = {"GameData", "FEData"};
    private TextView status;
    private Button pick;
    private File game;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        game = new File(getExternalFilesDir(null), "game");
        if (hasGame(game)) {
            startGame();
            return;
        }
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER);
        root.setPadding(48, 48, 48, 48);
        root.setBackgroundColor(Color.rgb(18, 18, 20));

        TextView title = new TextView(this);
        title.setText("Open Unleashed");
        title.setTextSize(24);
        title.setTextColor(Color.WHITE);
        title.setGravity(Gravity.CENTER);
        root.addView(title);

        status = new TextView(this);
        status.setText("Open-source engine for Need for Speed: Porsche Unleashed.\n"
                + "The game data is not included in this app.\n\n"
                + "Copy the folder of your own installed game (the one that contains GameData and FEData) "
                + "to the phone, then choose it below. GameData and FEData are copied into the app "
                + "(about 250 MB).\n\n"
                + "Alternatively copy both folders over USB to:\n" + game.getAbsolutePath());
        status.setTextSize(15);
        status.setTextColor(Color.LTGRAY);
        status.setGravity(Gravity.CENTER);
        status.setPadding(0, 32, 0, 32);
        root.addView(status);

        pick = new Button(this);
        pick.setText("Choose game folder");
        pick.setOnClickListener(v -> startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE), PICK_FOLDER));
        root.addView(pick);

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(Color.rgb(18, 18, 20));
        scroll.addView(root);
        setContentView(scroll);
    }

    /** Both folders present and no copy left half done (".copying" is removed when a copy ends). */
    private static boolean hasGame(File dir) {
        for (String n : NEEDED) if (!new File(dir, n).isDirectory()) return false;
        return !new File(dir, ".copying").exists();
    }

    private void startGame() {
        startActivity(new Intent(this, GameActivity.class));
        finish();
    }

    @Override
    protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req != PICK_FOLDER || res != RESULT_OK || data == null || data.getData() == null) return;
        final Uri tree = data.getData();
        pick.setEnabled(false);
        status.setText("Copying game files...");
        new Thread(() -> {
            String err = null;
            boolean found = false;
            try {
                String rootId = DocumentsContract.getTreeDocumentId(tree);
                // the picked folder itself, or one level below it (e.g. "Game Files")
                found = copyNeeded(tree, rootId, 0);
            } catch (Exception e) {
                err = e.toString();
            }
            final String error = err;
            final boolean ok = found && hasGame(game);
            runOnUiThread(() -> {
                if (error == null && ok) {
                    startGame();
                } else {
                    pick.setEnabled(true);
                    status.setText(error != null ? "Copy failed: " + error
                            : "That folder does not contain GameData and FEData. "
                              + "Please choose the folder of your installed game.");
                }
            });
        }).start();
    }

    /** Copy GameData and FEData found in this folder (or, failing that, in one of its sub-folders). */
    private boolean copyNeeded(Uri tree, String dirId, int depth) throws Exception {
        String[][] kids = list(tree, dirId);
        int hits = 0;
        for (String[] k : kids) {
            if (!DocumentsContract.Document.MIME_TYPE_DIR.equals(k[2])) continue;
            for (String n : NEEDED) if (n.equalsIgnoreCase(k[1])) hits++;
        }
        if (hits == NEEDED.length) {
            long[] copied = new long[1];
            File mark = new File(game, ".copying");
            if (!game.isDirectory() && !game.mkdirs()) throw new Exception("cannot create " + game);
            new FileOutputStream(mark).close();
            for (String[] k : kids) {
                for (String n : NEEDED) {
                    if (n.equalsIgnoreCase(k[1]) && DocumentsContract.Document.MIME_TYPE_DIR.equals(k[2]))
                        copyTree(tree, k[0], new File(game, n), copied);
                }
            }
            mark.delete();
            return true;
        }
        if (depth >= 1) return false;
        for (String[] k : kids) {
            if (DocumentsContract.Document.MIME_TYPE_DIR.equals(k[2]) && copyNeeded(tree, k[0], depth + 1))
                return true;
        }
        return false;
    }

    private String[][] list(Uri tree, String docId) {
        Uri children = DocumentsContract.buildChildDocumentsUriUsingTree(tree, docId);
        String[] cols = {DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                DocumentsContract.Document.COLUMN_MIME_TYPE};
        try (Cursor c = getContentResolver().query(children, cols, null, null, null)) {
            if (c == null) return new String[0][];
            String[][] out = new String[c.getCount()][];
            int i = 0;
            while (c.moveToNext()) out[i++] = new String[]{c.getString(0), c.getString(1), c.getString(2)};
            return out;
        }
    }

    private void copyTree(Uri tree, String docId, File dest, long[] copied) throws Exception {
        if (!dest.isDirectory() && !dest.mkdirs()) throw new Exception("cannot create " + dest);
        for (String[] k : list(tree, docId)) {
            File out = new File(dest, k[1]);
            if (DocumentsContract.Document.MIME_TYPE_DIR.equals(k[2])) {
                copyTree(tree, k[0], out, copied);
                continue;
            }
            Uri doc = DocumentsContract.buildDocumentUriUsingTree(tree, k[0]);
            try (InputStream in = getContentResolver().openInputStream(doc);
                 OutputStream os = new FileOutputStream(out)) {
                byte[] buf = new byte[1 << 16];
                int n;
                while ((n = in.read(buf)) > 0) {
                    os.write(buf, 0, n);
                    copied[0] += n;
                }
            }
            final long mb = copied[0] >> 20;
            final String cur = k[1];
            runOnUiThread(() -> status.setText("Copying game files... " + mb + " MB\n" + cur));
        }
    }
}
