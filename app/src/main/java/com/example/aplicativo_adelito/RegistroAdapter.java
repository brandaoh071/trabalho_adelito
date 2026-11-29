package com.example.aplicativo_adelito;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.util.LruCache;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;

import java.util.List;

public class RegistroAdapter extends ArrayAdapter<Registro> {

    private static final int TAMANHO_MINIATURA = 160;

    private final LruCache<String, Bitmap> miniaturas = new LruCache<>(50);

    public RegistroAdapter(Context context, List<Registro> registros) {
        super(context, 0, registros);
    }

    @NonNull
    @Override
    public View getView(int position, View convertView, @NonNull ViewGroup parent) {
        if (convertView == null) {
            convertView = LayoutInflater.from(getContext()).inflate(R.layout.item_registro, parent, false);
            convertView.findViewById(R.id.imgMiniatura).setClipToOutline(true);
        }
        Registro registro = getItem(position);
        if (registro == null) return convertView;

        Context contexto = getContext();
        TextView txtQuantidade = convertView.findViewById(R.id.txtQuantidade);
        TextView txtLocal = convertView.findViewById(R.id.txtLocal);

        exibirMiniatura(convertView.findViewById(R.id.imgMiniatura), registro);
        int quantidade = registro.getMidias().size();
        txtQuantidade.setVisibility(quantidade > 1 ? View.VISIBLE : View.GONE);
        txtQuantidade.setText(String.valueOf(quantidade));

        ((TextView) convertView.findViewById(R.id.txtObservacao)).setText(registro.getObservacao().isEmpty()
                ? contexto.getString(R.string.sem_observacao)
                : registro.getObservacao());
        ((TextView) convertView.findViewById(R.id.txtTemperatura))
                .setText(contexto.getString(R.string.temperatura_formato, registro.getTemperatura()));
        ((TextView) convertView.findViewById(R.id.txtDetalhes))
                .setText(contexto.getString(R.string.detalhes_formato,
                        contexto.getString(registro.getCondicao().nome),
                        registro.resumoMidias(contexto.getResources())));
        txtLocal.setVisibility(registro.temLocal() ? View.VISIBLE : View.GONE);
        if (registro.temLocal()) {
            txtLocal.setText(registro.getCidade().isEmpty() ? Mapas.coordenadas(registro) : registro.getCidade());
        }
        ((TextView) convertView.findViewById(R.id.txtData)).setText(registro.getDataCriacao());
        return convertView;
    }

    private void exibirMiniatura(ImageView imagem, Registro registro) {
        Midia capa = registro.getCapa();
        Bitmap bitmap = capa == null ? null : miniaturas.get(capa.getCaminho());
        if (bitmap == null && capa != null) {
            bitmap = Miniatura.carregar(capa, TAMANHO_MINIATURA);
            if (bitmap != null) miniaturas.put(capa.getCaminho(), bitmap);
        }
        imagem.setBackgroundTintList(ColorStateList.valueOf(
                ContextCompat.getColor(getContext(), registro.getCondicao().fundo)));
        if (bitmap != null) {
            imagem.setScaleType(ImageView.ScaleType.CENTER_CROP);
            imagem.setImageBitmap(bitmap);
        } else {
            imagem.setScaleType(ImageView.ScaleType.CENTER);
            imagem.setImageResource(registro.getCondicao().icone);
        }
    }
}
