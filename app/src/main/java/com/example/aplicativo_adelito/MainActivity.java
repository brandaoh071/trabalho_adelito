package com.example.aplicativo_adelito;

import android.content.Intent;
import android.graphics.Color;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.location.Location;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.activity.SystemBarStyle;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.chip.ChipGroup;

import org.osmdroid.util.BoundingBox;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.Marker;
import org.osmdroid.views.overlay.Polyline;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

public class MainActivity extends AppCompatActivity {

    public static final String EXTRA_FOCAR_ID = "focar_id";

    private static final double ZOOM_BRASIL = 4.0;
    private static final double ZOOM_RUA = 17.0;
    private static final GeoPoint CENTRO_BRASIL = new GeoPoint(-14.2, -51.9);

    private DatabaseHelper db;
    private final List<Registro> registros = new ArrayList<>();
    private final List<Registro> paradas = new ArrayList<>();
    private RegistroAdapter registroAdapter;
    private ParadaAdapter paradaAdapter;
    private Condicao filtro;
    private long focarId;

    private View telaRegistros;
    private View telaMapa;
    private TextView txtContador;
    private TextView txtVazioTitulo;
    private TextView txtVazioMensagem;
    private EditText edtBusca;
    private View campoBusca;
    private ChipGroup grupoFiltro;
    private BottomNavigationView navegacao;
    private MapView mapa;
    private MaterialButtonToggleGroup grupoPeriodo;
    private TextView txtResumoTrajeto;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Mapas.configurar(this);
        EdgeToEdge.enable(this,
                SystemBarStyle.dark(Color.TRANSPARENT),
                SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT));
        setContentView(R.layout.activity_main);
        db = new DatabaseHelper(this);

        telaRegistros = findViewById(R.id.telaRegistros);
        telaMapa = findViewById(R.id.telaMapa);
        txtContador = findViewById(R.id.txtContador);
        txtVazioTitulo = findViewById(R.id.txtVazioTitulo);
        txtVazioMensagem = findViewById(R.id.txtVazioMensagem);
        campoBusca = findViewById(R.id.campoBusca);
        edtBusca = findViewById(R.id.edtBusca);
        grupoFiltro = findViewById(R.id.grupoFiltro);
        navegacao = findViewById(R.id.navegacao);
        mapa = findViewById(R.id.mapa);
        grupoPeriodo = findViewById(R.id.grupoPeriodo);
        txtResumoTrajeto = findViewById(R.id.txtResumoTrajeto);

        aplicarMargensDoSistema();
        prepararRegistros();
        prepararMapa();

        navegacao.setOnItemSelectedListener(item -> {
            mostrarTela(item.getItemId() == R.id.nav_mapa);
            return true;
        });
        tratarIntent(getIntent());
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        tratarIntent(intent);
    }

    @Override
    protected void onResume() {
        super.onResume();
        mapa.onResume();
        carregarLista();
        if (telaMapa.getVisibility() == View.VISIBLE) carregarMapa(false);
    }

    @Override
    protected void onPause() {
        super.onPause();
        mapa.onPause();
    }

    private void aplicarMargensDoSistema() {
        View cabecalho = findViewById(R.id.cabecalho);
        View controlesMapa = findViewById(R.id.controlesMapa);
        int topoCabecalho = cabecalho.getPaddingTop();
        int topoControles = controlesMapa.getPaddingTop();
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets barras = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(barras.left, 0, barras.right, 0);
            cabecalho.setPadding(cabecalho.getPaddingLeft(), topoCabecalho + barras.top,
                    cabecalho.getPaddingRight(), cabecalho.getPaddingBottom());
            controlesMapa.setPadding(controlesMapa.getPaddingLeft(), topoControles + barras.top,
                    controlesMapa.getPaddingRight(), controlesMapa.getPaddingBottom());
            return insets;
        });
    }

    private void prepararRegistros() {
        ListView listaRegistros = findViewById(R.id.listaRegistros);
        registroAdapter = new RegistroAdapter(this, registros);
        listaRegistros.setAdapter(registroAdapter);
        listaRegistros.setEmptyView(findViewById(R.id.vazio));
        listaRegistros.setOnItemClickListener((parent, view, position, id) -> abrirDetalhe(registros.get(position)));

        findViewById(R.id.fabNovo).setOnClickListener(v -> startActivity(new Intent(this, FormularioActivity.class)));

        grupoFiltro.setOnCheckedStateChangeListener((grupo, ids) -> {
            int indice = grupo.indexOfChild(grupo.findViewById(ids.get(0)));
            filtro = indice == 0 ? null : Condicao.values()[indice - 1];
            carregarLista();
        });

        edtBusca.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) { }
            @Override public void afterTextChanged(Editable s) { carregarLista(); }
        });
    }

    private void prepararMapa() {
        Mapas.prepararVisual(mapa);
        mapa.getController().setZoom(ZOOM_BRASIL);
        mapa.getController().setCenter(CENTRO_BRASIL);

        ListView listaParadas = findViewById(R.id.listaParadas);
        paradaAdapter = new ParadaAdapter(this, paradas);
        listaParadas.setAdapter(paradaAdapter);
        listaParadas.setEmptyView(findViewById(R.id.txtSemTrajeto));
        listaParadas.setOnItemClickListener((parent, view, position, id) -> abrirDetalhe(paradas.get(position)));

        grupoPeriodo.addOnButtonCheckedListener((grupo, id, marcado) -> {
            if (marcado) carregarMapa(true);
        });
        findViewById(R.id.btnEnquadrar).setOnClickListener(v -> carregarMapa(true));
    }

    private void tratarIntent(Intent intent) {
        focarId = intent.getLongExtra(EXTRA_FOCAR_ID, 0);
        if (focarId == 0) return;
        intent.removeExtra(EXTRA_FOCAR_ID);
        if (navegacao.getSelectedItemId() == R.id.nav_mapa) {
            mostrarTela(true);
        } else {
            navegacao.setSelectedItemId(R.id.nav_mapa);
        }
    }

    private void mostrarTela(boolean exibirMapa) {
        telaRegistros.setVisibility(exibirMapa ? View.GONE : View.VISIBLE);
        telaMapa.setVisibility(exibirMapa ? View.VISIBLE : View.GONE);
        WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView())
                .setAppearanceLightStatusBars(exibirMapa);
        if (exibirMapa) carregarMapa(true);
    }

    private void carregarLista() {
        registros.clear();
        registros.addAll(db.listar(filtro, edtBusca.getText().toString().trim()));
        registroAdapter.notifyDataSetChanged();

        long total = db.contar();
        boolean semRegistros = total == 0;
        txtContador.setText(getString(R.string.contador, total));
        campoBusca.setVisibility(semRegistros ? View.GONE : View.VISIBLE);
        findViewById(R.id.rolagemFiltro).setVisibility(semRegistros ? View.GONE : View.VISIBLE);
        txtVazioTitulo.setText(semRegistros ? R.string.vazio_titulo : R.string.sem_resultados_titulo);
        txtVazioMensagem.setText(semRegistros ? R.string.vazio_mensagem : R.string.sem_resultados_mensagem);
    }

    private void carregarMapa(boolean enquadrar) {
        List<Registro> emOrdem = db.listarComLocal(inicioDoPeriodo());
        List<GeoPoint> pontos = new ArrayList<>();
        for (Registro registro : emOrdem) pontos.add(Mapas.ponto(registro));

        Mapas.limpar(mapa);
        if (pontos.size() > 1) mapa.getOverlays().add(criarTrajeto(pontos));
        for (int i = 0; i < emOrdem.size(); i++) {
            mapa.getOverlays().add(criarMarcador(emOrdem.get(i), i + 1, i == emOrdem.size() - 1));
        }
        mapa.invalidate();

        txtResumoTrajeto.setText(emOrdem.isEmpty()
                ? getString(R.string.nenhum_registro)
                : getString(R.string.trajeto_resumo,
                        getResources().getQuantityString(R.plurals.registros, emOrdem.size(), emOrdem.size()),
                        String.format(Locale.getDefault(), "%.1f", distanciaEmKm(emOrdem))));

        paradas.clear();
        paradas.addAll(emOrdem);
        Collections.reverse(paradas);
        paradaAdapter.notifyDataSetChanged();

        Registro focado = null;
        for (Registro registro : emOrdem) {
            if (registro.getId() == focarId) focado = registro;
        }
        if (focado != null) {
            mapa.getController().setZoom(ZOOM_RUA);
            mapa.getController().setCenter(Mapas.ponto(focado));
            focarId = 0;
        } else if (enquadrar) {
            enquadrar(pontos);
        }
    }

    private Polyline criarTrajeto(List<GeoPoint> pontos) {
        float densidade = getResources().getDisplayMetrics().density;
        Polyline trajeto = new Polyline(mapa);
        trajeto.setPoints(pontos);
        Paint pincel = trajeto.getOutlinePaint();
        pincel.setColor(ContextCompat.getColor(this, R.color.azul));
        pincel.setStrokeWidth(4 * densidade);
        pincel.setStrokeCap(Paint.Cap.ROUND);
        pincel.setPathEffect(new DashPathEffect(new float[]{2 * densidade, 9 * densidade}, 0));
        trajeto.setOnClickListener((linha, mapView, ponto) -> false);
        return trajeto;
    }

    private Marker criarMarcador(Registro registro, int numero, boolean maisRecente) {
        Marker marcador = new Marker(mapa);
        marcador.setPosition(Mapas.ponto(registro));
        marcador.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER);
        marcador.setIcon(Mapas.marcadorNumerado(this, numero, maisRecente));
        marcador.setOnMarkerClickListener((m, mapView) -> {
            abrirDetalhe(registro);
            return true;
        });
        return marcador;
    }

    private void enquadrar(List<GeoPoint> pontos) {
        if (pontos.isEmpty()) {
            mapa.getController().setZoom(ZOOM_BRASIL);
            mapa.getController().setCenter(CENTRO_BRASIL);
        } else if (pontos.size() == 1) {
            mapa.getController().setZoom(ZOOM_RUA);
            mapa.getController().setCenter(pontos.get(0));
        } else {
            BoundingBox area = BoundingBox.fromGeoPointsSafe(pontos).increaseByScale(1.5f);
            mapa.post(() -> mapa.zoomToBoundingBox(area, false));
        }
    }

    private long inicioDoPeriodo() {
        int marcado = grupoPeriodo.getCheckedButtonId();
        if (marcado == R.id.btnHoje) {
            Calendar hoje = Calendar.getInstance();
            hoje.set(Calendar.HOUR_OF_DAY, 0);
            hoje.set(Calendar.MINUTE, 0);
            hoje.set(Calendar.SECOND, 0);
            hoje.set(Calendar.MILLISECOND, 0);
            return hoje.getTimeInMillis();
        }
        if (marcado == R.id.btnSeteDias) {
            return System.currentTimeMillis() - TimeUnit.DAYS.toMillis(7);
        }
        return 0;
    }

    private static double distanciaEmKm(List<Registro> emOrdem) {
        float total = 0;
        float[] resultado = new float[1];
        for (int i = 1; i < emOrdem.size(); i++) {
            Registro anterior = emOrdem.get(i - 1);
            Registro atual = emOrdem.get(i);
            Location.distanceBetween(anterior.getLatitude(), anterior.getLongitude(),
                    atual.getLatitude(), atual.getLongitude(), resultado);
            total += resultado[0];
        }
        return total / 1000.0;
    }

    private void abrirDetalhe(Registro registro) {
        startActivity(new Intent(this, DetalheActivity.class).putExtra(DetalheActivity.EXTRA_ID, registro.getId()));
    }
}
