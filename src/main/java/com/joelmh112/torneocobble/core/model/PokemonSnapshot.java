package com.joelmh112.torneocobble.core.model;

import java.util.List;

public class PokemonSnapshot {

    public String uuid;      // si Cobblemon lo expone
    public String species;
    public int level;

    public String form;
    public String variant;
    public boolean shiny;

    public String ability;
    public String nature;

    public List<String> moves;   // hasta 4
    public String heldItem;      // puede ser null

    public int[] ivs;            // puede ser null
    public int[] evs;            // puede ser null
}
