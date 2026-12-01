package br.com.pi2.facetotem;

import android.content.Context;
import android.util.Log;
import android.widget.ArrayAdapter;
import android.widget.Spinner;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import br.com.pi2.facetotem.api.EstacaoResponse;
import br.com.pi2.facetotem.api.GestaoApi;
import br.com.pi2.facetotem.api.GestaoClient;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * Lista de estações da configuração escondida. Busca as estações cadastradas no painel web
 * (GET /catracas da API de gestão) e mostra num Spinner: "Nenhuma" desliga a liberação manual.
 * Se a estação salva não vier na lista (excluída ou API fora do ar), ela continua como opção,
 * para não perder a configuração só por abrir o diálogo.
 */
class SeletorEstacao {

    private static final String TAG = "FaceTotem";

    private final Context contexto;
    private final Spinner spinner;
    private final TextView status;
    private final long idSalvo;
    private final List<Long> ids = new ArrayList<>();
    private Call<List<EstacaoResponse>> chamada;

    SeletorEstacao(Context contexto, Spinner spinner, TextView status, long idSalvo) {
        this.contexto = contexto;
        this.spinner = spinner;
        this.status = status;
        this.idSalvo = idSalvo;
        mostrar(Collections.emptyList());
    }

    /** Busca as estações na URL digitada no diálogo (ainda não salva). */
    void carregar(String urlDigitada) {
        cancelar();
        String url = Config.normalizarUrlGestao(urlDigitada);
        if (url.isEmpty()) {
            status.setText(R.string.config_estacao_sem_url);
            return;
        }
        GestaoApi api;
        try {
            api = GestaoClient.para(url);
        } catch (IllegalArgumentException e) {
            status.setText(contexto.getString(R.string.config_estacao_erro, "URL inválida"));
            return;
        }

        status.setText(R.string.config_estacao_carregando);
        chamada = api.listarEstacoes();
        chamada.enqueue(new Callback<List<EstacaoResponse>>() {
            @Override
            public void onResponse(Call<List<EstacaoResponse>> call, Response<List<EstacaoResponse>> response) {
                if (call.isCanceled()) return;
                List<EstacaoResponse> estacoes = response.body();
                if (!response.isSuccessful() || estacoes == null) {
                    status.setText(contexto.getString(R.string.config_estacao_erro, "HTTP " + response.code()));
                    return;
                }
                mostrar(estacoes);
                status.setText(estacoes.isEmpty()
                        ? contexto.getString(R.string.config_estacao_vazia)
                        : contexto.getResources().getQuantityString(
                                R.plurals.config_estacao_qtd, estacoes.size(), estacoes.size()));
            }

            @Override
            public void onFailure(Call<List<EstacaoResponse>> call, Throwable t) {
                if (call.isCanceled()) return;
                Log.w(TAG, "Falha ao listar estações: " + t.getMessage());
                status.setText(contexto.getString(R.string.config_estacao_erro, "sem conexão"));
            }
        });
    }

    void cancelar() {
        if (chamada != null) {
            chamada.cancel();
            chamada = null;
        }
    }

    /** ID da estação escolhida; 0 = nenhuma. */
    long idSelecionado() {
        int posicao = spinner.getSelectedItemPosition();
        return posicao >= 0 && posicao < ids.size() ? ids.get(posicao) : 0;
    }

    private void mostrar(List<EstacaoResponse> estacoes) {
        // Na primeira vez vale a estação salva; ao atualizar a lista, a que está escolhida agora.
        long escolhido = ids.isEmpty() ? idSalvo : idSelecionado();

        ids.clear();
        List<String> rotulos = new ArrayList<>();
        ids.add(0L);
        rotulos.add(contexto.getString(R.string.config_estacao_nenhuma));

        boolean escolhidoNaLista = false;
        for (EstacaoResponse e : estacoes) {
            ids.add(e.id);
            rotulos.add(rotulo(e));
            escolhidoNaLista |= e.id == escolhido;
        }
        if (escolhido > 0 && !escolhidoNaLista) {
            ids.add(escolhido);
            rotulos.add(contexto.getString(R.string.config_estacao_fora_da_lista, escolhido));
        }

        ArrayAdapter<String> adapter = new ArrayAdapter<>(contexto, android.R.layout.simple_spinner_item, rotulos);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinner.setAdapter(adapter);
        spinner.setSelection(Math.max(0, ids.indexOf(escolhido)));
    }

    private static String rotulo(EstacaoResponse e) {
        String nome = e.nome == null ? "Estação" : e.nome;
        boolean temLocal = e.local != null && !e.local.trim().isEmpty();
        return nome + (temLocal ? " • " + e.local.trim() : "") + " (ID " + e.id + ")";
    }
}
