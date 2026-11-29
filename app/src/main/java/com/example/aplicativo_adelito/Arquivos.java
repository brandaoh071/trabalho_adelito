package com.example.aplicativo_adelito;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Environment;
import android.widget.Toast;

import androidx.core.content.FileProvider;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

final class Arquivos {

    private Arquivos() {
    }

    static File criar(Context contexto, String tipo) {
        String carimbo = new SimpleDateFormat("yyyyMMdd_HHmmss_SSS", Locale.US).format(new Date());
        boolean foto = Midia.TIPO_FOTO.equals(tipo);
        File pasta = contexto.getExternalFilesDir(foto ? Environment.DIRECTORY_PICTURES : Environment.DIRECTORY_MOVIES);
        return new File(pasta, (foto ? "FOTO_" : "VIDEO_") + carimbo + (foto ? ".jpg" : ".mp4"));
    }

    static Uri uri(Context contexto, File arquivo) {
        return FileProvider.getUriForFile(contexto, contexto.getPackageName() + ".fileprovider", arquivo);
    }

    static void apagar(String caminho) {
        File arquivo = new File(caminho);
        if (arquivo.exists()) arquivo.delete();
    }

    static void abrir(Activity activity, Midia midia) {
        File arquivo = new File(midia.getCaminho());
        if (!arquivo.exists()) {
            Toast.makeText(activity, R.string.arquivo_nao_encontrado, Toast.LENGTH_SHORT).show();
            return;
        }
        Intent intent = new Intent(Intent.ACTION_VIEW)
                .setDataAndType(uri(activity, arquivo), midia.isFoto() ? "image/*" : "video/*")
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        try {
            activity.startActivity(intent);
        } catch (ActivityNotFoundException e) {
            Toast.makeText(activity, R.string.sem_visualizador, Toast.LENGTH_SHORT).show();
        }
    }
}
