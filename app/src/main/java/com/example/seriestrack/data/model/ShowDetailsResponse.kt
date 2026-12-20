package com.example.seriestrack.data.model

import com.google.gson.JsonElement

// show-details renvoie la fiche "emballée" ds un objet tvShow : {"tvShow": {...}}
// ATTENTION : si le permalink n'existe pas l'API renvoie {"tvShow": []} (un tableau vide !)
// -> si on mettait direct ShowDetails ici Gson planterait ("Expected BEGIN_OBJECT but was
// BEGIN_ARRAY"). Donc on recupere le JSON brut et c'est le repository qui verifie
// que c'est bien un objet avant de le convertir.
data class ShowDetailsResponse(
    val tvShow: JsonElement?
)
