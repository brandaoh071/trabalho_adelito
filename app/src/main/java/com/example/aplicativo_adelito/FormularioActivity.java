package com.example.aplicativo_adelito;

import android.graphics.Color;
import android.content.ActivityNotFoundException;
import android.graphics.Bitmap;
import android.location.Location;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.SystemBarStyle;
import androidx.activity.OnBackPressedCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.textfield.TextInputLayout;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class FormularioActivity extends AppCompatActivity {

    public static final String EXTRA_ID = "id";

    private static final String ESTADO_ARQUIVO = "arquivo";
    private static final String ESTADO_TIPO = "tipo";
    private static final String ESTADO_NOVAS_TIPOS = "novasTipos";
    private static final String ESTADO_NOVAS_CAMINHOS = "novasCaminhos";
    private static final String ESTADO_POSICAO = "posicao";
    private static final String ESTADO_LUGAR = "lugar";
    private static final int TAMANHO_MINIATURA = 240;

    private DatabaseHelper db;
    private Localizador localizador;
    private Registro registro;
    private final List<Midia> removidas = new ArrayList<>();
    private File arquivoAtual;
    private String tipoAtual;
    private Location ultimaPosicao;

    private LinearLayout galeria;
    private TextView txtQuantidade;
    private TextView txtLocal;
    private TextView txtLocalDetalhe;
    private MaterialButtonToggleGroup grupoCondicao;
    private TextInputLayout campoTemperatura;
    private EditText edtTemperatura;
    private EditText edtObservacao;

    private final ActivityResultLauncher<Uri> tirarFotoLauncher =
            registerForActivityResult(new ActivityResultContracts.TakePicture(),
                    sucesso -> tratarCaptura(Boolean.TRUE.equals(sucesso)));

    private final ActivityResultLauncher<Uri> gravarVideoLauncher =
            registerForActivityResult(new ActivityResultContracts.CaptureVideo(),
                    sucesso -> tratarCaptura(Boolean.TRUE.equals(sucesso)));

    private final ActivityResultLauncher<String[]> permissaoLocalLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(),
                    resultado -> obterLocal());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this,
                SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
                SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT));
        setContentView(R.layout.activity_formulario);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.formulario), (v, insets) -> {
            Insets barras = insets.getInsets(WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.ime());
            v.setPadding(barras.left, barras.top, barras.right, barras.bottom);
            return insets;
        });

        db = new DatabaseHelper(this);
        localizador = new Localizador(this);
        long id = getIntent().getLongExtra(EXTRA_ID, 0);
        registro = id == 0 ? novoRegistro() : db.buscar(id);
        if (registro == null) {
            finish();
            return;
        }

        galeria = findViewById(R.id.galeria);
        txtQuantidade = findViewById(R.id.txtQuantidade);
        txtLocal = findViewById(R.id.txtLocal);
        txtLocalDetalhe = findViewById(R.id.txtLocalDetalhe);
        grupoCondicao = findViewById(R.id.grupoCondicao);
        campoTemperatura = findViewById(R.id.campoTemperatura);
        edtTemperatura = findViewById(R.id.edtTemperatura);
        edtObservacao = findViewById(R.id.edtObservacao);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setTitle(registro.isNovo() ? R.string.novo_registro : R.string.editar_registro);
        toolbar.setNavigationOnClickListener(v -> descartar());
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                descartar();
            }
        });

        grupoCondicao.check(grupoCondicao.getChildAt(registro.getCondicao().ordinal()).getId());
        if (!registro.isNovo()) edtTemperatura.setText(String.valueOf(registro.getTemperatura()));
        edtObservacao.setText(registro.getObservacao());

        findViewById(R.id.btnAdicionarFoto).setOnClickListener(v -> capturar(Midia.TIPO_FOTO));
        findViewById(R.id.btnAdicionarVideo).setOnClickListener(v -> capturar(Midia.TIPO_VIDEO));
        findViewById(R.id.btnSalvar).setOnClickListener(v -> salvar());

        if (savedInstanceState != null) restaurar(savedInstanceState);
        renderizarGaleria();

        if (!registro.isNovo() || registro.temLocal()) {
            mostrarLocal();
        } else if (localizador.temPermissao()) {
            obterLocal();
        } else {
            permissaoLocalLauncher.launch(Localizador.PERMISSOES);
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        localizador.encerrar();
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        if (arquivoAtual != null) outState.putString(ESTADO_ARQUIVO, arquivoAtual.getAbsolutePath());
        outState.putString(ESTADO_TIPO, tipoAtual);
        ArrayList<String> tipos = new ArrayList<>();
        ArrayList<String> caminhos = new ArrayList<>();
        for (Midia midia : registro.getMidias()) {
            if (midia.isNova()) {
                tipos.add(midia.getTipo());
                caminhos.add(midia.getCaminho());
            }
        }
        outState.putStringArrayList(ESTADO_NOVAS_TIPOS, tipos);
        outState.putStringArrayList(ESTADO_NOVAS_CAMINHOS, caminhos);
        if (registro.temLocal()) {
            outState.putDoubleArray(ESTADO_POSICAO, new double[]{registro.getLatitude(), registro.getLongitude()});
            outState.putString(ESTADO_LUGAR, registro.getCidade());
        }
    }

    private void restaurar(Bundle estado) {
        String caminho = estado.getString(ESTADO_ARQUIVO);
        if (caminho != null) arquivoAtual = new File(caminho);
        tipoAtual = estado.getString(ESTADO_TIPO);
        List<String> tipos = estado.getStringArrayList(ESTADO_NOVAS_TIPOS);
        List<String> caminhos = estado.getStringArrayList(ESTADO_NOVAS_CAMINHOS);
        if (tipos != null && caminhos != null) {
            for (int i = 0; i < tipos.size(); i++) registro.getMidias().add(new Midia(tipos.get(i), caminhos.get(i)));
        }
        double[] posicao = estado.getDoubleArray(ESTADO_POSICAO);
        if (posicao != null) {
            registro.setPosicao(posicao[0], posicao[1]);
            registro.setCidade(estado.getString(ESTADO_LUGAR));
        }
    }

    private Registro novoRegistro() {
        Registro novo = new Registro();
        Date agora = new Date();
        novo.setMomento(agora.getTime());
        novo.setDataCriacao(new SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(agora));
        return novo;
    }

    private void capturar(String tipo) {
        try {
            tipoAtual = tipo;
            arquivoAtual = Arquivos.criar(this, tipo);
            Uri uri = Arquivos.uri(this, arquivoAtual);
            if (Midia.TIPO_FOTO.equals(tipo)) {
                tirarFotoLauncher.launch(uri);
            } else {
                gravarVideoLauncher.launch(uri);
            }
        } catch (ActivityNotFoundException e) {
            mostrarAviso(R.string.sem_camera);
        }
    }

    private void tratarCaptura(boolean sucesso) {
        if (arquivoAtual == null) return;
        if (sucesso && arquivoAtual.exists() && arquivoAtual.length() > 0) {
            registro.getMidias().add(new Midia(tipoAtual, arquivoAtual.getAbsolutePath()));
            renderizarGaleria();
        } else {
            Arquivos.apagar(arquivoAtual.getAbsolutePath());
            mostrarAviso(R.string.captura_cancelada);
        }
        arquivoAtual = null;
    }

    private void renderizarGaleria() {
        galeria.removeAllViews();
        for (Midia midia : registro.getMidias()) {
            View item = getLayoutInflater().inflate(R.layout.item_galeria, galeria, false);
            ImageView imagem = item.findViewById(R.id.imgMidia);
            imagem.setClipToOutline(true);
            Bitmap miniatura = Miniatura.carregar(midia, TAMANHO_MINIATURA);
            if (miniatura != null) imagem.setImageBitmap(miniatura);
            item.findViewById(R.id.imgPlay).setVisibility(midia.isFoto() ? View.GONE : View.VISIBLE);
            imagem.setOnClickListener(v -> Arquivos.abrir(this, midia));
            item.findViewById(R.id.btnRemover).setOnClickListener(v -> remover(midia));
            galeria.addView(item);
        }
        int quantidade = registro.getMidias().size();
        findViewById(R.id.rolagemGaleria).setVisibility(quantidade == 0 ? View.GONE : View.VISIBLE);
        txtQuantidade.setText(quantidade == 0
                ? getString(R.string.nenhum_item)
                : getResources().getQuantityString(R.plurals.itens, quantidade, quantidade));
    }

    private void remover(Midia midia) {
        registro.getMidias().remove(midia);
        if (midia.isNova()) {
            Arquivos.apagar(midia.getCaminho());
        } else {
            removidas.add(midia);
        }
        renderizarGaleria();
    }

    private void obterLocal() {
        txtLocal.setText(R.string.local_obtendo);
        txtLocalDetalhe.setText(R.string.local_aguarde);
        localizador.obter((posicao, lugar) -> {
            if (posicao != null) {
                ultimaPosicao = posicao;
                registro.setPosicao(posicao.getLatitude(), posicao.getLongitude());
            }
            if (lugar != null) registro.setCidade(lugar);
            mostrarLocal();
        });
    }

    private void mostrarLocal() {
        if (!registro.temLocal()) {
            txtLocal.setText(R.string.local_indisponivel);
            txtLocalDetalhe.setText(R.string.local_dica);
            return;
        }
        txtLocal.setText(registro.getCidade().isEmpty() ? Mapas.coordenadas(registro) : registro.getCidade());
        txtLocalDetalhe.setText(ultimaPosicao != null && ultimaPosicao.hasAccuracy()
                ? getString(R.string.local_precisao, Math.round(ultimaPosicao.getAccuracy()), Mapas.coordenadas(registro))
                : Mapas.coordenadas(registro));
    }

    private void salvar() {
        if (registro.getMidias().isEmpty()) {
            mostrarAviso(R.string.adicione_midia);
            return;
        }
        int temperatura;
        try {
            temperatura = Integer.parseInt(edtTemperatura.getText().toString().trim());
        } catch (NumberFormatException e) {
            campoTemperatura.setError(getString(R.string.informe_temperatura));
            return;
        }
        int indice = grupoCondicao.indexOfChild(findViewById(grupoCondicao.getCheckedButtonId()));
        registro.setCondicao(Condicao.values()[indice]);
        registro.setTemperatura(temperatura);
        registro.setObservacao(edtObservacao.getText().toString().trim());

        db.salvar(registro, removidas);
        for (Midia midia : removidas) Arquivos.apagar(midia.getCaminho());
        mostrarAviso(R.string.registro_salvo);
        finish();
    }

    private void descartar() {
        for (Midia midia : registro.getMidias()) {
            if (midia.isNova()) Arquivos.apagar(midia.getCaminho());
        }
        finish();
    }

    private void mostrarAviso(int mensagem) {
        Toast.makeText(this, mensagem, Toast.LENGTH_SHORT).show();
    }
}
