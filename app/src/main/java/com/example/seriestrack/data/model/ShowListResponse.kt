package com.example.seriestrack.data.model

import com.google.gson.annotations.SerializedName

// reponse de most-popular ET de search (meme format pr les 2)
// ex : {"total":30420,"page":1,"pages":1521,"tv_shows":[...]}
// rq : qd la recherche ne trouve rien -> total=0, pages=0 et tv_shows=[]
data class ShowListResponse(
    // total : on l'a vu en nombre pdt l'etape 0 mais le sujet previent que certains nombres
    // arrivent en String -> String? accepte les 2 (Gson convertit 30420 en "30420")
    val total: String?,
    val page: Int,
    val pages: Int, // nb total de pages -> sert a savoir qd arreter la pagination
    @SerializedName("tv_shows")
    val tvShows: List<TvShow>? // nullable par securité (Gson ignore le null-safety de Kotlin)
)
