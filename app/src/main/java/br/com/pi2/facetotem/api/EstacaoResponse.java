package br.com.pi2.facetotem.api;

import com.google.gson.annotations.SerializedName;

/** Estação cadastrada no painel web (GET /catracas da API de gestão). */
public class EstacaoResponse {

    @SerializedName("id")
    public long id;

    @SerializedName("nome")
    public String nome;

    @SerializedName("local")
    public String local;
}
