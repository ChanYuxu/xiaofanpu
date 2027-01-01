package com.xiaofanpu.app;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.ImageDecoder;
import android.net.Uri;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;

/** Keep the user's photo in private storage, independent of temporary picker access. */
final class DishPhotos {
    private final Context context;

    DishPhotos(Context context) {
        this.context = context.getApplicationContext();
    }

    private File file(Recipe recipe) {
        if (RecipeRepository.getRecipeById(recipe.id) == null) throw new IllegalArgumentException();
        return new File(context.getFilesDir(), "dish-" + recipe.id);
    }

    boolean has(Recipe recipe) {
        return RecipeRepository.getRecipeById(recipe.id) != null && file(recipe).exists();
    }

    boolean reset(Recipe recipe) {
        return file(recipe).delete();
    }

    void importFrom(Recipe recipe, Uri source) throws IOException {
        if (!"content".equals(source.getScheme())) throw new IOException();
        File temp = File.createTempFile("photo", ".tmp", context.getCacheDir());
        try {
            try (InputStream in = context.getContentResolver().openInputStream(source);
                 FileOutputStream out = new FileOutputStream(temp)) {
                if (in == null) throw new IOException();
                byte[] bytes = new byte[16384];
                int total = 0;
                for (int n; (n = in.read(bytes)) != -1;) {
                    total += n;
                    if (total > 20 * 1024 * 1024) throw new IOException();
                    out.write(bytes, 0, n);
                }
            }
            if (read(temp, 160) == null) throw new IOException();
            Files.move(temp.toPath(), file(recipe).toPath(), StandardCopyOption.REPLACE_EXISTING);
        } finally {
            if (temp.exists()) temp.delete();
        }
    }

    Bitmap read(Recipe recipe, int target) throws IOException {
        return read(file(recipe), target);
    }

    private Bitmap read(File file, int target) throws IOException {
        BitmapFactory.Options opts = new BitmapFactory.Options();
        opts.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(file.getPath(), opts);
        int longest = Math.max(opts.outWidth, opts.outHeight);
        int shortest = Math.min(opts.outWidth, opts.outHeight);
        if (shortest <= 0 || longest > 20000 || longest > 8 * shortest) throw new IOException();
        int size = Math.min(2048, Math.round((float) target * longest / shortest));
        if (android.os.Build.VERSION.SDK_INT >= 28) {
            return ImageDecoder.decodeBitmap(ImageDecoder.createSource(file), (decoder, info, source) -> {
                int w = info.getSize().getWidth();
                int h = info.getSize().getHeight();
                float scale = Math.min(1f, (float) size / Math.max(w, h));
                decoder.setTargetSize(Math.max(1, Math.round(w * scale)), Math.max(1, Math.round(h * scale)));
            });
        }
        opts.inJustDecodeBounds = false;
        opts.inSampleSize = 1;
        while (longest / opts.inSampleSize > size * 2) opts.inSampleSize *= 2;
        return BitmapFactory.decodeFile(file.getPath(), opts);
    }
}
