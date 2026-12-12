package net.puertasbunker;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Files;
import java.nio.file.Path;

/** Config en config/puertasbunker.json */
public class Config {
    /** Tamaños [ancho, alto] que aparecen en la pestaña creativa. */
    public int[][] presets = { {8, 11}, {3, 2}, {3, 3}, {4, 3}, {5, 4}, {6, 6}, {10, 10} };
    /** Click derecho abre/cierra. */
    public boolean abrirConClic = true;
    /** Si true, solo creativo u operadores (nivel 2) pueden abrir con click. */
    public boolean soloOperadores = false;
    /** Segundos hasta cierre automático (0 = desactivado). */
    public int cierreAutomaticoSegundos = 0;
    /** true = estira toda la textura sobre la puerta; false = recorta a escala original. */
    public boolean estirarTextura = false;

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    public static Config cargar() {
        Path f = FabricLoader.getInstance().getConfigDir().resolve("puertasbunker.json");
        try {
            if (Files.exists(f)) {
                Config c = GSON.fromJson(Files.readString(f), Config.class);
                if (c != null) { if (c.presets == null) c.presets = new Config().presets; return c; }
            }
            Config c = new Config();
            Files.writeString(f, GSON.toJson(c));
            return c;
        } catch (Exception e) {
            System.err.println("[puertasbunker] No se pudo leer la config: " + e);
            return new Config();
        }
    }
}
