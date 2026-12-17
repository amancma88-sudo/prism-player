package com.example.prismplayer;

import android.Manifest;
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

    private void list(PluginCall call) {
        String[] cols = { MediaStore.Video.Media.DATA,
            MediaStore.Video.Media.DISPLAY_NAME, "bucket_display_name" };
        JSArray videos = new JSArray();
        try (Cursor c = getContext().getContentResolver().query(
                MediaStore.Video.Media.EXTERNAL_CONTENT_URI, cols, null, null,
                MediaStore.Video.Media.DATE_ADDED + " DESC")) {
            while (c != null && c.moveToNext()) {
                JSObject v = new JSObject();
                v.put("path", c.getString(0));
                v.put("name", c.getString(1));
                v.put("folder", c.getString(2));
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
