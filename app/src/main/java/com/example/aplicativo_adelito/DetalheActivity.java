package com.example.aplicativo_adelito;

import android.graphics.Color;
import android.annotation.SuppressLint;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.activity.SystemBarStyle;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.Marker;

public class DetalheActivity extends AppCompatActivity {

    public static final String EXTRA_ID = "id";

    private static final int TAMANHO_FOTO = 1080;
    private static final int TAMANHO_MINIATURA = 160;
    private static final double ZOOM_MINIMAPA = 16.0;

    private DatabaseHelper db;
    private Registro registro;
    private int indiceAtual;

    private ImageView imgPrincipal;
    private View imgPlayPrincipal;
    private TextView txtContador;
    private LinearLayout miniaturas;
    private View cartaoLocal;
    private MapView miniMapa;

    @SuppressLint("ClickableViewAccessibility")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Mapas.configurar(this);
        EdgeToEdge.enable(this,
                SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
                SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT));
        setContentView(R.layout.activity_detalhe);
        db = new DatabaseHelper(this);

        imgPrincipal = findViewById(R.id.imgPrincipal);
        imgPlayPrincipal = findViewById(R.id.imgPlayPrincipal);
        txtContador = findViewById(R.id.txtContador);
        miniaturas = findViewById(R.id.miniaturas);
        cartaoLocal = findViewById(R.id.cartaoLocal);
        miniMapa = findViewById(R.id.miniMapa);

        View btnVoltar = findViewById(R.id.btnVoltar);
        View rodape = findViewById(R.id.rodape);
        int margemVoltar = ((LinearLayout.LayoutParams) findViewById(R.id.espacoTopo).getLayoutParams()).height;
        int baseRodape = rodape.getPaddingBottom();
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.detalhe), (v, insets) -> {
            Insets barras = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            View espaco = findViewById(R.id.espacoTopo);
            espaco.getLayoutParams().height = margemVoltar + barras.top;
            espaco.requestLayout();
            rodape.setPadding(rodape.getPaddingLeft(), rodape.getPaddingTop(), rodape.getPaddingRight(), baseRodape + barras.bottom);
            return insets;
        });

        cartaoLocal.setClipToOutline(true);
        Mapas.prepararVisual(miniMapa);
        miniMapa.setOnTouchListener((v, evento) -> true);

        btnVoltar.setOnClickListener(v -> finish());
        imgPrincipal.setOnClickListener(v -> Arquivos.abrir(this, registro.getMidias().get(indiceAtual)));
        findViewById(R.id.btnEditar).setOnClickListener(v -> startActivity(
                new Intent(this, FormularioActivity.class).putExtra(FormularioActivity.EXTRA_ID, registro.getId())));
        findViewById(R.id.btnExcluir).setOnClickListener(v -> confirmarExclusao());
        findViewById(R.id.btnVerNoMapa).setOnClickListener(v -> startActivity(new Intent(this, MainActivity.class)
                .putExtra(MainActivity.EXTRA_FOCAR_ID, registro.getId())
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP)));
    }

    @Override
    protected void onResume() {
        super.onResume();
        miniMapa.onResume();
        registro = db.buscar(getIntent().getLongExtra(EXTRA_ID, 0));
        if (registro == null) {
            finish();
            return;
        }
        preencher();
    }

    @Override
    protected void onPause() {
        super.onPause();
        miniMapa.onPause();
    }

    private void preencher() {
        ((TextView) findViewById(R.id.txtObservacao)).setText(registro.getObservacao().isEmpty()
                ? getString(R.string.sem_observacao)
                : registro.getObservacao());
        ((TextView) findViewById(R.id.txtTemperatura)).setText(getString(R.string.temperatura_formato, registro.getTemperatura()));
        ((TextView) findViewById(R.id.txtData)).setText(registro.getDataCriacao());

        TextView txtCondicao = findViewById(R.id.txtCondicao);
        txtCondicao.setText(registro.getCondicao().nome);
        txtCondicao.setCompoundDrawablesRelativeWithIntrinsicBounds(registro.getCondicao().icone, 0, 0, 0);
        txtCondicao.setBackgroundTintList(ColorStateList.valueOf(ContextCompat.getColor(this, registro.getCondicao().fundo)));
        findViewById(R.id.cabecalhoMidia).setBackgroundColor(ContextCompat.getColor(this, registro.getCondicao().fundo));

        renderizarMiniaturas();
        mostrarMidia(Math.min(indiceAtual, registro.getMidias().size() - 1));
        preencherLocal();
    }

    private void renderizarMiniaturas() {
        miniaturas.removeAllViews();
        for (int i = 0; i < registro.getMidias().size(); i++) {
            Midia midia = registro.getMidias().get(i);
            View item = getLayoutInflater().inflate(R.layout.item_miniatura, miniaturas, false);
            ImageView imagem = item.findViewById(R.id.imgMiniatura);
            imagem.setClipToOutline(true);
            Bitmap bitmap = Miniatura.carregar(midia, TAMANHO_MINIATURA);
            if (bitmap != null) imagem.setImageBitmap(bitmap);
            item.findViewById(R.id.imgPlay).setVisibility(midia.isFoto() ? View.GONE : View.VISIBLE);
            int indice = i;
            item.setOnClickListener(v -> mostrarMidia(indice));
            miniaturas.addView(item);
        }
        miniaturas.setVisibility(registro.getMidias().size() > 1 ? View.VISIBLE : View.GONE);
    }

    private void mostrarMidia(int indice) {
        int total = registro.getMidias().size();
        txtContador.setVisibility(total > 1 ? View.VISIBLE : View.GONE);
        if (total == 0) {
            imgPrincipal.setScaleType(ImageView.ScaleType.CENTER);
            imgPrincipal.setImageResource(registro.getCondicao().icone);
            imgPlayPrincipal.setVisibility(View.GONE);
            return;
        }
        indiceAtual = indice;
        Midia midia = registro.getMidias().get(indice);
        Bitmap bitmap = Miniatura.carregar(midia, TAMANHO_FOTO);
        if (bitmap != null) {
            imgPrincipal.setScaleType(ImageView.ScaleType.CENTER_CROP);
            imgPrincipal.setImageBitmap(bitmap);
        } else {
            imgPrincipal.setScaleType(ImageView.ScaleType.CENTER);
            imgPrincipal.setImageResource(registro.getCondicao().icone);
        }
        imgPlayPrincipal.setVisibility(midia.isFoto() ? View.GONE : View.VISIBLE);
        txtContador.setText(getString(R.string.contador_midia, indice + 1, total));
        for (int i = 0; i < miniaturas.getChildCount(); i++) {
            miniaturas.getChildAt(i).setSelected(i == indice);
        }
    }

    private void preencherLocal() {
        cartaoLocal.setVisibility(registro.temLocal() ? View.VISIBLE : View.GONE);
        if (!registro.temLocal()) return;
        ((TextView) findViewById(R.id.txtLocal)).setText(registro.getCidade().isEmpty()
                ? getString(R.string.local_sem_nome)
                : registro.getCidade());
        ((TextView) findViewById(R.id.txtCoordenadas)).setText(Mapas.coordenadas(registro));

        Marker marcador = new Marker(miniMapa);
        marcador.setPosition(Mapas.ponto(registro));
        marcador.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);
        marcador.setIcon(ContextCompat.getDrawable(this, R.drawable.ic_pino));
        marcador.setInfoWindow(null);
        Mapas.limpar(miniMapa);
        miniMapa.getOverlays().add(marcador);
        miniMapa.getController().setZoom(ZOOM_MINIMAPA);
        miniMapa.getController().setCenter(Mapas.ponto(registro));
        miniMapa.invalidate();
    }

    private void confirmarExclusao() {
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.excluir_titulo)
                .setMessage(R.string.excluir_mensagem)
                .setPositiveButton(R.string.excluir, (d, w) -> {
                    db.excluir(registro.getId());
                    for (Midia midia : registro.getMidias()) Arquivos.apagar(midia.getCaminho());
                    finish();
                })
                .setNegativeButton(R.string.cancelar, null)
                .show();
    }
}
