package com.example.seriestrack.navigation

import kotlinx.serialization.Serializable

// routes typées (slide 71) : plus besoin de construire des "detail/{id}" a la main

// ecran de depart, pas d'argument -> object
@Serializable
object ShowList

// fiche d'une serie : on passe le permalink (ex "the-flash") car c'est ce que
// show-details attend ds le param q
@Serializable
data class ShowDetail(val permalink: String)
