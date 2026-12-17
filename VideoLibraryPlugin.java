package com.example.prismplayer;

import android.Manifest;
import android.content.ContentUris;
import android.graphics.Bitmap;
import android.util.Base64;
import android.util.Size;
import android.view.Window;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import java.io.ByteArrayOutputStream;
import android.database.Cursor;
import android.os.Build;
import android.provider.MediaStore;
import com.getcapacitor.*;
import com.getcapacitor.annotation.*;

@CapacitorPlugin(name = "VideoLibrary", permissions = {
    @Permission(alias = "video", strings = { Manifest.permission.READ_MEDIA_VIDEO }),
    @Permission(alias = "storage", strings = { Manifest.permission.READ_EXTERNAL_STORAGE })
})
public class VideoLibraryPlugin extends Plugin {
    private String alias() {
        return Build.VERSION.SDK_INT >= 33 ? "video" : "storage";
    }

    @PluginMethod
    public void scan(PluginCall call) {
        if (getPermissionState(alias()) != PermissionState.GRANTED)
            requestPermissionForAlias(alias(), call, "afterPermission");
        else list(call);
    }

    @PermissionCallback
    private void afterPermission(PluginCall call) {
        if (getPermissionState(alias()) == PermissionState.GRANTED) list(call);
        else call.reject("Permission denied");
    }

    @PluginMethod
    public void thumb(PluginCall call) {
        try {
            long id = Long.parseLong(call.getString("id"));
            Bitmap b;
            if (Build.VERSION.SDK_INT >= 29) {
                b = getContext().getContentResolver().loadThumbnail(
                    ContentUris.withAppendedId(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, id),
                    new Size(320, 200), null);
            } else {
                b = MediaStore.Video.Thumbnails.getThumbnail(getContext().getContentResolver(),
                    id, MediaStore.Video.Thumbnails.MINI_KIND, null);
            }
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            b.compress(Bitmap.CompressFormat.JPEG, 70, bytes);
            JSObject out = new JSObject();
            out.put("data", "data:image/jpeg;base64,"
                + Base64.encodeToString(bytes.toByteArray(), Base64.NO_WRAP));
            call.resolve(out);
        } catch (Exception e) {
            call.reject("No thumbnail");
        }
    }

    @PluginMethod
    public void fullscreen(PluginCall call) {
        boolean on = Boolean.TRUE.equals(call.getBoolean("on", false));
        getActivity().runOnUiThread(() -> {
            Window w = getActivity().getWindow();
            WindowInsetsControllerCompat c = WindowCompat.getInsetsController(w, w.getDecorView());
            c.setSystemBarsBehavior(
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
            if (on) c.hide(WindowInsetsCompat.Type.systemBars());
            else c.show(WindowInsetsCompat.Type.systemBars());
            call.resolve();
        });
    }

    private void list(PluginCall call) {
        String[] cols = { MediaStore.Video.Media.DATA,
            MediaStore.Video.Media.DISPLAY_NAME, "bucket_display_name",
            "_id", "duration", "width", "height" };
        JSArray videos = new JSArray();
        try (Cursor c = getContext().getContentResolver().query(
                MediaStore.Video.Media.EXTERNAL_CONTENT_URI, cols, null, null,
                MediaStore.Video.Media.DATE_ADDED + " DESC")) {
            while (c != null && c.moveToNext()) {
                JSObject v = new JSObject();
                v.put("path", c.getString(0));
                v.put("name", c.getString(1));
                v.put("folder", c.getString(2));
                v.put("id", c.getString(3));
                v.put("duration", c.getLong(4) / 1000.0);
                v.put("width", c.getInt(5));
                v.put("height", c.getInt(6));
                videos.put(v);
            }
        } catch (Exception e) {
            call.reject(e.getMessage());
            return;
        }
        JSObject out = new JSObject();
        out.put("videos", videos);
        call.resolve(out);
    }
}
