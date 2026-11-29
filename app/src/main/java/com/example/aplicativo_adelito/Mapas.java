package com.example.aplicativo_adelito;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;

import androidx.core.content.ContextCompat;

import org.osmdroid.config.Configuration;
import org.osmdroid.tileprovider.tilesource.XYTileSource;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.CustomZoomButtonsController;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.CopyrightOverlay;

import java.util.Locale;

final class Mapas {

    private static final XYTileSource OPENSTREETMAP = new XYTileSource("OpenStreetMapDE", 0, 19, 256, ".png",
            new String[]{"https://tile.openstreetmap.de/"}, "© OpenStreetMap contributors");

    private Mapas() {
    }

    static void configurar(Context contexto) {
        Configuration.getInstance().load(contexto, contexto.getSharedPreferences("osmdroid", Context.MODE_PRIVATE));
        Configuration.getInstance().setUserAgentValue("DiarioDoTempo/1.0 (Android)");
    }

    static void prepararVisual(MapView mapa) {
        mapa.setTileSource(OPENSTREETMAP);
        mapa.setMultiTouchControls(true);
        mapa.setTilesScaledToDpi(true);
        mapa.getZoomController().setVisibility(CustomZoomButtonsController.Visibility.NEVER);
        limpar(mapa);
    }

    static void limpar(MapView mapa) {
        mapa.getOverlays().clear();
        CopyrightOverlay creditos = new CopyrightOverlay(mapa.getContext());
        creditos.setAlignRight(true);
        mapa.getOverlays().add(creditos);
    }

    static GeoPoint ponto(Registro registro) {
        return new GeoPoint(registro.getLatitude(), registro.getLongitude());
    }

    static String coordenadas(Registro registro) {
        return String.format(Locale.US, "%.5f, %.5f", registro.getLatitude(), registro.getLongitude());
    }

    static Drawable marcadorNumerado(Context contexto, int numero, boolean destaque) {
        float densidade = contexto.getResources().getDisplayMetrics().density;
        int tamanho = Math.round((destaque ? 36 : 28) * densidade);
        int azul = ContextCompat.getColor(contexto, R.color.azul);
        int branco = ContextCompat.getColor(contexto, R.color.branco);
        float raio = tamanho / 2f;

        Bitmap bitmap = Bitmap.createBitmap(tamanho, tamanho, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        Paint pincel = new Paint(Paint.ANTI_ALIAS_FLAG);
        pincel.setColor(destaque ? branco : azul);
        canvas.drawCircle(raio, raio, raio, pincel);
        pincel.setColor(destaque ? azul : branco);
        canvas.drawCircle(raio, raio, raio - 3 * densidade, pincel);
        pincel.setColor(destaque ? branco : azul);
        pincel.setTextSize((destaque ? 14 : 12) * densidade);
        pincel.setFakeBoldText(true);
        pincel.setTextAlign(Paint.Align.CENTER);
        canvas.drawText(String.valueOf(numero), raio, raio - (pincel.descent() + pincel.ascent()) / 2, pincel);
        return new BitmapDrawable(contexto.getResources(), bitmap);
    }
}
