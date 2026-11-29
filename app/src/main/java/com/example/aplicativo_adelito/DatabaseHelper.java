package com.example.aplicativo_adelito;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.DatabaseUtils;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.text.TextUtils;

import java.util.ArrayList;
import java.util.List;

public class DatabaseHelper extends SQLiteOpenHelper {

    private static final String NOME_BANCO = "diario_tempo.db";
    private static final int VERSAO_BANCO = 3;

    public static final String TABELA_REGISTROS = "registros";
    public static final String TABELA_MIDIAS = "midias";

    public static final String COL_ID = "id";
    public static final String COL_CONDICAO = "condicao";
    public static final String COL_TEMPERATURA = "temperatura";
    public static final String COL_OBSERVACAO = "observacao";
    public static final String COL_DATA = "data_criacao";
    public static final String COL_MOMENTO = "momento";
    public static final String COL_LATITUDE = "latitude";
    public static final String COL_LONGITUDE = "longitude";
    public static final String COL_CIDADE = "cidade";

    public static final String COL_REGISTRO_ID = "registro_id";
    public static final String COL_TIPO = "tipo";
    public static final String COL_CAMINHO = "caminho";

    private static final String SQL_CRIAR_REGISTROS_V1 =
            "CREATE TABLE " + TABELA_REGISTROS + " (" +
                    COL_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    COL_TIPO + " TEXT NOT NULL, " +
                    COL_CAMINHO + " TEXT NOT NULL, " +
                    COL_OBSERVACAO + " TEXT, " +
                    COL_DATA + " TEXT NOT NULL)";

    public DatabaseHelper(Context context) {
        super(context, NOME_BANCO, null, VERSAO_BANCO);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL(SQL_CRIAR_REGISTROS_V1);
        onUpgrade(db, 1, VERSAO_BANCO);
    }

    @Override
    public void onOpen(SQLiteDatabase db) {
        super.onOpen(db);
        if (!db.isReadOnly()) db.execSQL("PRAGMA foreign_keys = ON");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int versaoAntiga, int versaoNova) {
        if (versaoAntiga < 2) {
            db.execSQL("ALTER TABLE " + TABELA_REGISTROS + " ADD COLUMN " + COL_CONDICAO + " TEXT NOT NULL DEFAULT '" + Condicao.SOL.name() + "'");
            db.execSQL("ALTER TABLE " + TABELA_REGISTROS + " ADD COLUMN " + COL_TEMPERATURA + " INTEGER NOT NULL DEFAULT 0");
        }
        if (versaoAntiga < 3) {
            db.execSQL("ALTER TABLE " + TABELA_REGISTROS + " RENAME TO registros_v2");
            db.execSQL("CREATE TABLE " + TABELA_REGISTROS + " (" +
                    COL_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    COL_CONDICAO + " TEXT NOT NULL, " +
                    COL_TEMPERATURA + " INTEGER NOT NULL, " +
                    COL_OBSERVACAO + " TEXT, " +
                    COL_DATA + " TEXT NOT NULL, " +
                    COL_MOMENTO + " INTEGER NOT NULL DEFAULT 0, " +
                    COL_LATITUDE + " REAL, " +
                    COL_LONGITUDE + " REAL, " +
                    COL_CIDADE + " TEXT)");
            db.execSQL("CREATE TABLE " + TABELA_MIDIAS + " (" +
                    COL_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    COL_REGISTRO_ID + " INTEGER NOT NULL REFERENCES " + TABELA_REGISTROS + "(" + COL_ID + ") ON DELETE CASCADE, " +
                    COL_TIPO + " TEXT NOT NULL, " +
                    COL_CAMINHO + " TEXT NOT NULL)");
            db.execSQL("CREATE INDEX idx_midias_registro ON " + TABELA_MIDIAS + "(" + COL_REGISTRO_ID + ")");
            db.execSQL("INSERT INTO " + TABELA_REGISTROS + " (" + COL_ID + ", " + COL_CONDICAO + ", " + COL_TEMPERATURA + ", " + COL_OBSERVACAO + ", " + COL_DATA + ") " +
                    "SELECT " + COL_ID + ", " + COL_CONDICAO + ", " + COL_TEMPERATURA + ", " + COL_OBSERVACAO + ", " + COL_DATA + " FROM registros_v2");
            db.execSQL("INSERT INTO " + TABELA_MIDIAS + " (" + COL_REGISTRO_ID + ", " + COL_TIPO + ", " + COL_CAMINHO + ") " +
                    "SELECT " + COL_ID + ", " + COL_TIPO + ", " + COL_CAMINHO + " FROM registros_v2");
            db.execSQL("DROP TABLE registros_v2");
        }
    }

    public long salvar(Registro registro, List<Midia> removidas) {
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            ContentValues valores = valoresDoRegistro(registro);
            if (registro.isNovo()) {
                registro.setId(db.insertOrThrow(TABELA_REGISTROS, null, valores));
            } else {
                db.update(TABELA_REGISTROS, valores, COL_ID + " = ?", argumentos(registro.getId()));
            }
            for (Midia midia : removidas) {
                db.delete(TABELA_MIDIAS, COL_ID + " = ?", argumentos(midia.getId()));
            }
            for (Midia midia : registro.getMidias()) {
                if (midia.isNova()) midia.setId(db.insertOrThrow(TABELA_MIDIAS, null, valoresDaMidia(registro.getId(), midia)));
            }
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
        return registro.getId();
    }

    public List<Registro> listar(Condicao condicao, String busca) {
        List<String> filtros = new ArrayList<>();
        List<String> valores = new ArrayList<>();
        if (condicao != null) {
            filtros.add(COL_CONDICAO + " = ?");
            valores.add(condicao.name());
        }
        if (!busca.isEmpty()) {
            filtros.add("(" + COL_OBSERVACAO + " LIKE ? OR " + COL_CIDADE + " LIKE ?)");
            valores.add("%" + busca + "%");
            valores.add("%" + busca + "%");
        }
        String where = filtros.isEmpty() ? null : TextUtils.join(" AND ", filtros);
        return consultar(where, valores.toArray(new String[0]), COL_MOMENTO + " DESC, " + COL_ID + " DESC");
    }

    public List<Registro> listarComLocal(long desde) {
        return consultar(COL_LATITUDE + " IS NOT NULL AND " + COL_MOMENTO + " >= ?",
                argumentos(desde), COL_MOMENTO + " ASC, " + COL_ID + " ASC");
    }

    public Registro buscar(long id) {
        List<Registro> encontrados = consultar(COL_ID + " = ?", argumentos(id), null);
        return encontrados.isEmpty() ? null : encontrados.get(0);
    }

    public long contar() {
        return DatabaseUtils.queryNumEntries(getReadableDatabase(), TABELA_REGISTROS);
    }

    public int excluir(long id) {
        return getWritableDatabase().delete(TABELA_REGISTROS, COL_ID + " = ?", argumentos(id));
    }

    private List<Registro> consultar(String where, String[] valores, String ordem) {
        SQLiteDatabase db = getReadableDatabase();
        List<Registro> lista = new ArrayList<>();
        try (Cursor cursor = db.query(TABELA_REGISTROS, null, where, valores, null, null, ordem)) {
            while (cursor.moveToNext()) {
                Registro registro = new Registro();
                registro.setId(cursor.getLong(cursor.getColumnIndexOrThrow(COL_ID)));
                registro.setCondicao(Condicao.valueOf(cursor.getString(cursor.getColumnIndexOrThrow(COL_CONDICAO))));
                registro.setTemperatura(cursor.getInt(cursor.getColumnIndexOrThrow(COL_TEMPERATURA)));
                registro.setObservacao(cursor.getString(cursor.getColumnIndexOrThrow(COL_OBSERVACAO)));
                registro.setDataCriacao(cursor.getString(cursor.getColumnIndexOrThrow(COL_DATA)));
                registro.setMomento(cursor.getLong(cursor.getColumnIndexOrThrow(COL_MOMENTO)));
                registro.setPosicao(lerDouble(cursor, COL_LATITUDE), lerDouble(cursor, COL_LONGITUDE));
                registro.setCidade(cursor.getString(cursor.getColumnIndexOrThrow(COL_CIDADE)));
                carregarMidias(db, registro);
                lista.add(registro);
            }
        }
        return lista;
    }

    private void carregarMidias(SQLiteDatabase db, Registro registro) {
        try (Cursor cursor = db.query(TABELA_MIDIAS, null, COL_REGISTRO_ID + " = ?",
                argumentos(registro.getId()), null, null, COL_ID + " ASC")) {
            while (cursor.moveToNext()) {
                registro.getMidias().add(new Midia(
                        cursor.getLong(cursor.getColumnIndexOrThrow(COL_ID)),
                        cursor.getString(cursor.getColumnIndexOrThrow(COL_TIPO)),
                        cursor.getString(cursor.getColumnIndexOrThrow(COL_CAMINHO))));
            }
        }
    }

    private static Double lerDouble(Cursor cursor, String coluna) {
        int indice = cursor.getColumnIndexOrThrow(coluna);
        return cursor.isNull(indice) ? null : cursor.getDouble(indice);
    }

    private static String[] argumentos(long valor) {
        return new String[]{String.valueOf(valor)};
    }

    private static ContentValues valoresDoRegistro(Registro registro) {
        ContentValues valores = new ContentValues();
        valores.put(COL_CONDICAO, registro.getCondicao().name());
        valores.put(COL_TEMPERATURA, registro.getTemperatura());
        valores.put(COL_OBSERVACAO, registro.getObservacao());
        valores.put(COL_DATA, registro.getDataCriacao());
        valores.put(COL_MOMENTO, registro.getMomento());
        valores.put(COL_LATITUDE, registro.getLatitude());
        valores.put(COL_LONGITUDE, registro.getLongitude());
        valores.put(COL_CIDADE, registro.getCidade());
        return valores;
    }

    private static ContentValues valoresDaMidia(long registroId, Midia midia) {
        ContentValues valores = new ContentValues();
        valores.put(COL_REGISTRO_ID, registroId);
        valores.put(COL_TIPO, midia.getTipo());
        valores.put(COL_CAMINHO, midia.getCaminho());
        return valores;
    }
}
