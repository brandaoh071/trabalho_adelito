package com.example.aplicativo_adelito;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Matrix;
import android.media.ExifInterface;
import android.media.MediaMetadataRetriever;
import android.media.ThumbnailUtils;

import java.io.IOException;

final class Miniatura {

    private Miniatura() {
    }

    static Bitmap carregar(Midia midia, int tamanho) {
        return midia.isFoto()
                ? daFoto(midia.getCaminho(), tamanho)
                : doVideo(midia.getCaminho(), tamanho);
    }

    private static Bitmap daFoto(String caminho, int tamanho) {
        BitmapFactory.Options opcoes = new BitmapFactory.Options();
        opcoes.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(caminho, opcoes);
        if (opcoes.outWidth <= 0 || opcoes.outHeight <= 0) return null;

        int fator = 1;
        while (opcoes.outWidth / (fator * 2) >= tamanho && opcoes.outHeight / (fator * 2) >= tamanho) {
            fator *= 2;
        }
        opcoes.inJustDecodeBounds = false;
        opcoes.inSampleSize = fator;
        Bitmap bitmap = BitmapFactory.decodeFile(caminho, opcoes);
        return bitmap == null ? null : girarConformeExif(bitmap, caminho);
    }

    private static Bitmap girarConformeExif(Bitmap bitmap, String caminho) {
        int graus;
        try {
            switch (new ExifInterface(caminho).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                case ExifInterface.ORIENTATION_ROTATE_90: graus = 90; break;
                case ExifInterface.ORIENTATION_ROTATE_180: graus = 180; break;
                case ExifInterface.ORIENTATION_ROTATE_270: graus = 270; break;
                default: return bitmap;
            }
        } catch (IOException e) {
            return bitmap;
        }
        Matrix matriz = new Matrix();
        matriz.postRotate(graus);
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.getWidth(), bitmap.getHeight(), matriz, true);
    }

    private static Bitmap doVideo(String caminho, int tamanho) {
        MediaMetadataRetriever retriever = new MediaMetadataRetriever();
        try {
            retriever.setDataSource(caminho);
            Bitmap quadro = retriever.getFrameAtTime();
            return quadro == null ? null : ThumbnailUtils.extractThumbnail(quadro, tamanho, tamanho, ThumbnailUtils.OPTIONS_RECYCLE_INPUT);
        } catch (RuntimeException e) {
            return null;
        } finally {
            try {
                retriever.release();
            } catch (Exception ignorada) {
            }
        }
    }
}
