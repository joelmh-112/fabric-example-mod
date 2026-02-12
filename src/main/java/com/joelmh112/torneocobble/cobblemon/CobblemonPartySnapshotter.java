package com.joelmh112.torneocobble.cobblemon;

import com.joelmh112.torneocobble.core.model.PartySnapshot;
import com.joelmh112.torneocobble.core.model.PokemonSnapshot;
import net.minecraft.server.network.ServerPlayerEntity;

import java.lang.reflect.Method;
import java.util.*;

public class CobblemonPartySnapshotter {

    /**
     * Lee party y devuelve snapshot. Lanza RuntimeException si no puede leer.
     */
    public static PartySnapshot snapshot(ServerPlayerEntity player) {
        try {
            Object partyStore = getPartyStore(player);
            List<?> party = getPartyList(partyStore);

            PartySnapshot snap = new PartySnapshot();
            for (Object pokemon : party) {
                if (pokemon == null) {
                    continue;
                }
                snap.party.add(snapshotPokemon(pokemon));
                if (snap.party.size() >= 6) {
                    break;
                }
            }
            return snap;
        } catch (Exception e) {
            throw new RuntimeException("No se pudo leer la party de Cobblemon. ¿Cobblemon cargado y versión compatible?", e);
        }
    }

    // -------- Internals (reflexión) --------
    /**
     * Intenta conseguir el "party store" desde Cobblemon.
     */
    private static Object getPartyStore(ServerPlayerEntity player) throws Exception {
        // Intento 1: Cobblemon.INSTANCE.getStorage().getParty(playerUuid) / getParty(player)
        Class<?> cobblemon = Class.forName("com.cobblemon.mod.common.Cobblemon");
        Object instance = getStaticFieldOrGetter(cobblemon, "INSTANCE");
        if (instance == null) {
            instance = getStaticFieldOrGetter(cobblemon, "instance");
        }
        if (instance == null) {
            instance = getStaticFieldOrGetter(cobblemon, "Companion"); // Kotlin
        }
        // Busca un método getStorage()
        Method getStorage = findNoArgMethod(instance.getClass(), "getStorage", "storage");
        Object storage = getStorage.invoke(instance);

        // Busca métodos tipo getParty(UUID) / getParty(ServerPlayerEntity)
        UUID uuid = player.getUuid();

        Method m = findMethod(storage.getClass(), new String[]{"getParty", "party"}, UUID.class);
        if (m != null) {
            return m.invoke(storage, uuid);
        }

        m = findMethod(storage.getClass(), new String[]{"getParty", "party"}, player.getClass());
        if (m != null) {
            return m.invoke(storage, player);
        }

        // Intento 2: storage.getPartyStore(uuid) / getPartyStore
        m = findMethod(storage.getClass(), new String[]{"getPartyStore", "partyStore"}, UUID.class);
        if (m != null) {
            return m.invoke(storage, uuid);
        }

        throw new NoSuchMethodException("No encontré getParty(...) en Cobblemon storage");
    }

    /**
     * Saca lista de pokemon del party store (6 slots).
     */
    private static List<?> getPartyList(Object partyStore) throws Exception {
        // métodos típicos: getAll(), getPokemon(), getSlots(), asList(), iterator...
        Method all = findNoArgMethod(partyStore.getClass(), "getAll", "all", "asList", "toList");
        if (all != null) {
            Object res = all.invoke(partyStore);
            if (res instanceof List<?> l) {
                return l;
            }
        }

        // fallback: intentar get(int)
        Method get = findMethod(partyStore.getClass(), new String[]{"get", "getPokemon", "getAt"}, int.class);
        if (get != null) {
            List<Object> out = new ArrayList<>();
            for (int i = 0; i < 6; i++) {
                out.add(get.invoke(partyStore, i));
            }
            return out;
        }

        throw new NoSuchMethodException("No pude obtener lista de pokémon del party store");
    }

    private static PokemonSnapshot snapshotPokemon(Object pokemon) throws Exception {
        PokemonSnapshot ps = new PokemonSnapshot();

        // species (identifier o nombre)
        Object species = callNoArg(pokemon, "getSpecies", "species");
        ps.species = stringish(species);

        // level
        Object lvl = callNoArg(pokemon, "getLevel", "level");
        ps.level = (lvl instanceof Number n) ? n.intValue() : 0;

        // shiny
        Object shiny = callNoArg(pokemon, "isShiny", "getShiny", "shiny");
        ps.shiny = shiny instanceof Boolean b && b;

        // ability / nature / form / variant (si existen)
        ps.ability = stringish(callNoArg(pokemon, "getAbility", "ability"));
        ps.nature = stringish(callNoArg(pokemon, "getNature", "nature"));
        ps.form = stringish(callNoArg(pokemon, "getForm", "form"));
        ps.variant = stringish(callNoArg(pokemon, "getVariant", "variant"));

        // held item
        Object held = callNoArg(pokemon, "getHeldItem", "heldItem", "getItem");
        ps.heldItem = stringish(held);

        ps.moves = extractMoveIds(pokemon);

        // IV/EV: si hay getters
        ps.ivs = toStatArray(callNoArg(pokemon, "getIvs", "ivs", "getIVs"));
        ps.evs = toStatArray(callNoArg(pokemon, "getEvs", "evs", "getEVs"));

        // uuid (si existe)
        ps.uuid = stringish(callNoArg(pokemon, "getUuid", "uuid", "getId", "id"));

        return ps;
    }

    // -------- helpers --------
    private static Object getStaticFieldOrGetter(Class<?> cls, String name) {
        try {
            return cls.getField(name).get(null);
        } catch (Exception ignored) {
        }
        try {
            return cls.getMethod("get" + cap(name)).invoke(null);
        } catch (Exception ignored) {
        }
        return null;
    }

    private static Method findNoArgMethod(Class<?> cls, String... names) {
        for (String n : names) {
            try {
                return cls.getMethod(n);
            } catch (Exception ignored) {
            }
        }
        return null;
    }

    private static Method findMethod(Class<?> cls, String[] names, Class<?>... params) {
        for (String n : names) {
            try {
                return cls.getMethod(n, params);
            } catch (Exception ignored) {
            }
        }
        return null;
    }

    private static Object callNoArg(Object obj, String... names) {
        if (obj == null) {
            return null;
        }
        Method m = findNoArgMethod(obj.getClass(), names);
        if (m == null) {
            return null;
        }
        try {
            return m.invoke(obj);
        } catch (Exception e) {
            return null;
        }
    }

    private static String cap(String s) {
        return s.isEmpty() ? s : (Character.toUpperCase(s.charAt(0)) + s.substring(1));
    }

    private static String stringish(Object o) {
        if (o == null) {
            return null;
        }
        return o.toString();
    }

    private static List<String> toStringList(Object obj) {
        if (obj == null) {
            return List.of();
        }
        if (obj instanceof Iterable<?> it) {
            List<String> out = new ArrayList<>();
            for (Object x : it) {
                if (x != null) {
                    out.add(x.toString());
                }
            }
            return out;
        }
        if (obj.getClass().isArray()) {
            int len = java.lang.reflect.Array.getLength(obj);
            List<String> out = new ArrayList<>();
            for (int i = 0; i < len; i++) {
                Object x = java.lang.reflect.Array.get(obj, i);
                if (x != null) {
                    out.add(x.toString());
                }
            }
            return out;
        }
        return List.of(obj.toString());
    }

    private static int[] toIntArray(Object obj) {
        if (obj == null) {
            return null;
        }
        if (obj instanceof int[] a) {
            return a;
        }
        if (obj instanceof Integer[] a) {
            int[] out = new int[a.length];
            for (int i = 0; i < a.length; i++) {
                out[i] = (a[i] == null ? 0 : a[i]);
            }
            return out;
        }
        if (obj instanceof Iterable<?> it) {
            List<Integer> tmp = new ArrayList<>();
            for (Object x : it) {
                if (x instanceof Number n) {
                    tmp.add(n.intValue());
                }
            }
            int[] out = new int[tmp.size()];
            for (int i = 0; i < tmp.size(); i++) {
                out[i] = tmp.get(i);
            }
            return out;
        }
        return null;
    }

    private static List<String> extractMoveIds(Object pokemon) {
        // 1) Intento típico: pokemon.getMoveSet()
        Object moveSet = callNoArg(pokemon, "getMoveSet", "moveSet");
        if (moveSet != null) {
            // a) MoveSet.getMoves() / moves()
            Object movesObj = callNoArg(moveSet, "getMoves", "moves");
            List<String> fromList = extractIdsFromMoveList(movesObj);
            if (!fromList.isEmpty()) {
                return fromList;
            }

            // b) fallback: 4 slots (getMove(int) / getAt(int))
            for (String methodName : new String[]{"getMove", "getAt"}) {
                Method m = findMethod(moveSet.getClass(), new String[]{methodName}, int.class);
                if (m != null) {
                    List<String> out = new ArrayList<>();
                    for (int i = 0; i < 4; i++) {
                        try {
                            Object mv = m.invoke(moveSet, i);
                            String id = moveToId(mv);
                            if (id != null && !id.isBlank()) {
                                out.add(id);
                            }
                        } catch (Exception ignored) {
                        }
                    }
                    if (!out.isEmpty()) {
                        return out;
                    }
                }
            }
        }

        // 2) Último intento: algunos builds exponen pokemon.getMoves()
        Object direct = callNoArg(pokemon, "getMoves", "moves");
        List<String> directList = extractIdsFromMoveList(direct);
        if (!directList.isEmpty()) {
            return directList;
        }

        return List.of();
    }

    private static List<String> extractIdsFromMoveList(Object movesObj) {
        if (movesObj == null) {
            return List.of();
        }

        List<String> out = new ArrayList<>();

        if (movesObj instanceof Iterable<?> it) {
            for (Object mv : it) {
                String id = moveToId(mv);
                if (id != null && !id.isBlank()) {
                    out.add(id);
                }
            }
            return out;
        }

        if (movesObj.getClass().isArray()) {
            int len = java.lang.reflect.Array.getLength(movesObj);
            for (int i = 0; i < len; i++) {
                Object mv = java.lang.reflect.Array.get(movesObj, i);
                String id = moveToId(mv);
                if (id != null && !id.isBlank()) {
                    out.add(id);
                }
            }
            return out;
        }

        // si es un solo objeto
        String id = moveToId(movesObj);
        if (id != null && !id.isBlank()) {
            out.add(id);
        }
        return out;
    }

    /**
     * Convierte un objeto "Move" (o lo que sea) a un identificador útil.
     * Intentamos template/id/resourceIdentifier, y si no, toString.
     */
    private static String moveToId(Object move) {
        if (move == null) {
            return null;
        }

        // move.getTemplate()
        Object template = callNoArg(move, "getTemplate", "template");
        if (template != null) {
            Object rid = callNoArg(template, "getResourceIdentifier", "getId", "id", "resourceIdentifier");
            if (rid != null) {
                return rid.toString();
            }
        }

        // move.getId() directo
        Object rid2 = callNoArg(move, "getResourceIdentifier", "getId", "id");
        if (rid2 != null) {
            return rid2.toString();
        }

        // move.getName()
        Object name = callNoArg(move, "getName", "name");
        if (name != null) {
            return name.toString();
        }

        // fallback total
        return move.toString();
    }

    // Orden estándar competitivo
    private static final String[] STAT_KEYS = {"HP", "ATTACK", "DEFENSE", "SPECIAL_ATTACK", "SPECIAL_DEFENSE", "SPEED"};
    private static final String[] STAT_KEYS_ALT = {"HP", "ATK", "DEF", "SPA", "SPD", "SPE"};

    private static int[] extractStatArray(Object pokemon, String[] getterNames) {
        Object container = null;
        for (String g : getterNames) {
            container = callNoArg(pokemon, g);
            if (container != null) {
                break;
            }
        }
        if (container == null) {
            return null;
        }

        // 1) Si ya es int[] / Integer[] / Iterable -> intentamos directo
        int[] direct = toIntArray(container);
        if (direct != null && direct.length > 0) {
            // si viniese en otro orden, no podemos saber; pero al menos no devolvemos vacío
            return direct;
        }

        // 2) Intentar getters tipo getHp/getAttack...
        int[] viaGetters = tryExtractViaNamedGetters(container);
        if (viaGetters != null) {
            return viaGetters;
        }

        // 3) Intentar método get(stat) con enum Stats
        int[] viaStatsEnum = tryExtractViaStatsEnum(container);
        if (viaStatsEnum != null) {
            return viaStatsEnum;
        }

        // 4) Intentar Map (asMap/toMap/getValues…)
        int[] viaMap = tryExtractViaMap(container);
        if (viaMap != null) {
            return viaMap;
        }

        return null;
    }

    private static int[] tryExtractViaNamedGetters(Object container) {
        String[][] candidates = {
            {"getHp", "hp"},
            {"getAttack", "attack", "getAtk", "atk"},
            {"getDefense", "defense", "getDef", "def"},
            {"getSpecialAttack", "specialAttack", "getSpAttack", "spAttack", "getSpa", "spa"},
            {"getSpecialDefense", "specialDefense", "getSpDefense", "spDefense", "getSpd", "spd"},
            {"getSpeed", "speed", "getSpe", "spe"}
        };

        int[] out = new int[6];
        boolean any = false;

        for (int i = 0; i < 6; i++) {
            Object v = callNoArg(container, candidates[i]);
            if (v instanceof Number n) {
                out[i] = n.intValue();
                any = true;
            }
        }
        return any ? out : null;
    }

    private static int[] tryExtractViaStatsEnum(Object container) {
        // buscar un método tipo get(Stat) / getValue(Stat)
        Method getter = null;
        for (String name : new String[]{"get", "getValue", "valueOf", "getStat"}) {
            for (Method m : container.getClass().getMethods()) {
                if (!m.getName().equals(name)) {
                    continue;
                }
                if (m.getParameterCount() != 1) {
                    continue;
                }
                Class<?> p = m.getParameterTypes()[0];
                if (p.isEnum()) {
                    getter = m;
                    break;
                }
            }
            if (getter != null) {
                break;
            }
        }
        if (getter == null) {
            return null;
        }

        Class<?> enumType = getter.getParameterTypes()[0];
        Object[] constants = enumType.getEnumConstants();
        if (constants == null || constants.length == 0) {
            return null;
        }

        int[] out = new int[6];
        boolean any = false;

        for (int i = 0; i < 6; i++) {
            Object statConst = findEnumConstant(constants, STAT_KEYS[i], STAT_KEYS_ALT[i]);
            if (statConst == null) {
                continue;
            }

            try {
                Object v = getter.invoke(container, statConst);
                if (v instanceof Number n) {
                    out[i] = n.intValue();
                    any = true;
                }
            } catch (Exception ignored) {
            }
        }

        return any ? out : null;
    }

    private static Object findEnumConstant(Object[] constants, String primary, String alt) {
        for (Object c : constants) {
            if (c == null) {
                continue;
            }
            String n = c.toString().toUpperCase(Locale.ROOT);
            if (n.equals(primary) || n.contains(primary)) {
                return c;
            }
        }
        for (Object c : constants) {
            if (c == null) {
                continue;
            }
            String n = c.toString().toUpperCase(Locale.ROOT);
            if (n.equals(alt) || n.contains(alt)) {
                return c;
            }
        }
        return null;
    }

    @SuppressWarnings("unchecked")
    private static int[] tryExtractViaMap(Object container) {
        Object mapObj = callNoArg(container, "asMap", "toMap", "getMap", "values", "getValues");
        if (!(mapObj instanceof Map<?, ?> map)) {
            return null;
        }

        int[] out = new int[6];
        boolean any = false;

        for (int i = 0; i < 6; i++) {
            Integer v = findStatInMap(map, STAT_KEYS[i], STAT_KEYS_ALT[i]);
            if (v != null) {
                out[i] = v;
                any = true;
            }
        }
        return any ? out : null;
    }

    private static Integer findStatInMap(Map<?, ?> map, String primary, String alt) {
        for (Map.Entry<?, ?> e : map.entrySet()) {
            String k = String.valueOf(e.getKey()).toUpperCase(Locale.ROOT);
            if (k.equals(primary) || k.contains(primary) || k.equals(alt) || k.contains(alt)) {
                Object v = e.getValue();
                if (v instanceof Number n) {
                    return n.intValue();
                }
            }
        }
        return null;
    }

    private static int[] toStatArray(Object obj) {
        if (obj == null) return null;

        // Orden fijo:
        // 0 HP, 1 ATTACK, 2 DEFENCE, 3 SPECIAL_ATTACK, 4 SPECIAL_DEFENCE, 5 SPEED
        int[] out = new int[6];

        if (obj instanceof Iterable<?> it) {
            for (Object entry : it) {
                if (entry == null) continue;

                // Normalmente: "HP=31"
                String s = entry.toString();
                int eq = s.indexOf('=');
                if (eq <= 0 || eq >= s.length() - 1) continue;

                String key = s.substring(0, eq).trim();
                String valStr = s.substring(eq + 1).trim();

                int val;
                try {
                    val = Integer.parseInt(valStr);
                } catch (NumberFormatException ignored) {
                    continue;
                }

                switch (key) {
                    case "HP" -> out[0] = val;
                    case "ATTACK" -> out[1] = val;
                    case "DEFENCE" -> out[2] = val;
                    case "SPECIAL_ATTACK" -> out[3] = val;
                    case "SPECIAL_DEFENCE" -> out[4] = val;
                    case "SPEED" -> out[5] = val;
                }
            }
            return out;
        }

        // Fallback: intenta tu conversor viejo por si viene como números
        int[] fallback = toIntArray(obj);
        return fallback;
    }



}
