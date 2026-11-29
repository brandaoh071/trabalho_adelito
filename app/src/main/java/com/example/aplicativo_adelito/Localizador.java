package com.example.aplicativo_adelito;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.Context;
import android.content.pm.PackageManager;
import android.location.Address;
import android.location.Geocoder;
import android.location.Location;
import android.location.LocationManager;
import android.os.Build;
import android.os.CancellationSignal;

import androidx.core.content.ContextCompat;
import androidx.core.location.LocationManagerCompat;
import androidx.core.util.Consumer;

import java.io.IOException;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.Executor;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

final class Localizador {

    static final String[] PERMISSOES = {
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION
    };

    interface Ouvinte {
        void aoAtualizar(Location posicao, String lugar);
    }

    private final Context contexto;
    private final LocationManager gerenciador;
    private final Executor principal;
    private final ExecutorService segundoPlano = Executors.newSingleThreadExecutor();
    private final CancellationSignal cancelamento = new CancellationSignal();

    Localizador(Context contexto) {
        this.contexto = contexto.getApplicationContext();
        this.gerenciador = (LocationManager) contexto.getSystemService(Context.LOCATION_SERVICE);
        this.principal = ContextCompat.getMainExecutor(contexto);
    }

    boolean temPermissao() {
        return permitido(Manifest.permission.ACCESS_FINE_LOCATION) || permitido(Manifest.permission.ACCESS_COARSE_LOCATION);
    }

    @SuppressLint("MissingPermission")
    void obter(Ouvinte ouvinte) {
        String provedor = escolherProvedor();
        if (!temPermissao() || provedor == null) {
            ouvinte.aoAtualizar(null, null);
            return;
        }
        LocationManagerCompat.getCurrentLocation(gerenciador, provedor, cancelamento, principal, posicao -> {
            ouvinte.aoAtualizar(posicao, null);
            if (posicao != null) buscarLugar(posicao, ouvinte);
        });
    }

    void encerrar() {
        cancelamento.cancel();
        segundoPlano.shutdown();
    }

    private String escolherProvedor() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && gerenciador.isProviderEnabled(LocationManager.FUSED_PROVIDER)) {
            return LocationManager.FUSED_PROVIDER;
        }
        if (permitido(Manifest.permission.ACCESS_FINE_LOCATION) && gerenciador.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
            return LocationManager.GPS_PROVIDER;
        }
        if (gerenciador.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) {
            return LocationManager.NETWORK_PROVIDER;
        }
        return null;
    }

    private void buscarLugar(Location posicao, Ouvinte ouvinte) {
        if (!Geocoder.isPresent()) return;
        Geocoder geocoder = new Geocoder(contexto, Locale.getDefault());
        Consumer<List<Address>> entregar = enderecos -> {
            String lugar = nomeDoLugar(enderecos);
            if (lugar != null) principal.execute(() -> ouvinte.aoAtualizar(posicao, lugar));
        };
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            geocoder.getFromLocation(posicao.getLatitude(), posicao.getLongitude(), 1, entregar::accept);
        } else {
            segundoPlano.execute(() -> entregar.accept(buscarSincrono(geocoder, posicao)));
        }
    }

    @SuppressWarnings("deprecation")
    private static List<Address> buscarSincrono(Geocoder geocoder, Location posicao) {
        try {
            return geocoder.getFromLocation(posicao.getLatitude(), posicao.getLongitude(), 1);
        } catch (IOException e) {
            return null;
        }
    }

    private static String nomeDoLugar(List<Address> enderecos) {
        if (enderecos == null || enderecos.isEmpty()) return null;
        Address endereco = enderecos.get(0);
        String bairro = endereco.getSubLocality();
        String cidade = endereco.getLocality() != null ? endereco.getLocality() : endereco.getSubAdminArea();
        if (cidade == null) return bairro;
        return bairro == null ? cidade : bairro + ", " + cidade;
    }

    private boolean permitido(String permissao) {
        return ContextCompat.checkSelfPermission(contexto, permissao) == PackageManager.PERMISSION_GRANTED;
    }
}
