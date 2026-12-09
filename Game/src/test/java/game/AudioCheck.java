package game;

import entity.monster.BulletHellBoss;
import entity.monster.CalculusBookBoss;
import entity.monster.ChronosOverlordBoss;
import entity.monster.IceBearBoss;
import entity.monster.Monster;
import entity.monster.PointFMonster;
import entity.monster.TouhouBoss;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;

/** Run with assertions enabled (-ea -Djava.awt.headless=true). Verifies audio assets and adaptive music logic. */
public class AudioCheck {
    public static void main(String[] args) throws Exception {
        verifySoundResources();
        verifySoundEffectConfig();
        verifyAdaptiveMusic();
        verifyMusicVolumeMath();
        System.out.println("PASS: AudioCheck (all BGM/SFX assets, adaptive tracks, volume scaling, repeat cooldowns)");
    }

    private static void verifySoundResources() throws Exception {
        String[] required = {
                "bgm_menu", "bgm_calm", "bgm_battle", "bgm_boss",
                "bgm_ice", "bgm_calculus", "bgm_chronos", "bgm_touhou",
                "shoot", "shoot_electric", "turret_shoot", "boss_volley",
                "boss_charge", "boss_growl", "boss_impact", "boss_spawn",
                "buy", "claw", "craft", "dash", "equip", "explosion",
                "game_over", "gate_hit", "hammer_impact", "heal", "hit",
                "interact", "monster_die", "monster_murmur", "pickup",
                "place", "player_hurt", "repair", "shield", "step",
                "ui_click", "ui_error", "ultimate", "victory",
                "wave_start", "wave_warning"
        };
        for (String name : required) {
            URL url = SoundEffect.class.getResource("/sounds/" + name + ".wav");
            assert url != null : "Missing sound resource: " + name;
            try (AudioInputStream stream = AudioSystem.getAudioInputStream(url)) {
                assert stream.getFrameLength() > 0 : "Empty WAV audio frames: " + name;
            }
        }
    }

    private static void verifySoundEffectConfig() {
        assert Math.abs(SoundEffect.getVolume() - 0.90f) < 0.001f
                : "Expected default volume 0.90f, got " + SoundEffect.getVolume();
        assert SoundEffect.repeatMillis("monster_murmur") == 4200;
        assert SoundEffect.repeatMillis("boss_growl") == 2200;
        assert SoundEffect.repeatMillis("claw") == 380;
        assert SoundEffect.repeatMillis("monster_die") == 380;
        assert SoundEffect.repeatMillis("hit") == 150;
        assert SoundEffect.repeatMillis("pickup") == 150;
        assert SoundEffect.repeatMillis("shoot") == 65;

        float orig = SoundEffect.getVolume();
        SoundEffect.setVolume(0.5f);
        assert Math.abs(SoundEffect.getVolume() - 0.5f) < 0.001f;
        SoundEffect.setVolume(-1f);
        assert SoundEffect.getVolume() == 0f;
        SoundEffect.setVolume(2f);
        assert SoundEffect.getVolume() == 1f;
        SoundEffect.setVolume(orig);
    }

    private static void verifyAdaptiveMusic() {
        GamePanel gp = new GamePanel();
        GameMusic music = new GameMusic();

        assert music.selectTrack(GameState.TITLE, List.of()) == GameMusic.Track.MENU;
        assert music.selectTrack(GameState.INTRO, List.of()) == GameMusic.Track.MENU;
        assert music.selectTrack(GameState.WORKSHOP, List.of()) == GameMusic.Track.CALM;
        assert music.selectTrack(GameState.GAME_OVER, List.of()) == GameMusic.Track.SILENCE;

        // Hysteresis: < 6 -> CALM, >= 6 -> BATTLE, 3..5 stays BATTLE, <= 2 -> CALM
        List<Monster> crowd = new ArrayList<>();
        for (int i = 0; i < 5; i++) crowd.add(new PointFMonster(gp, 500 + i * 10, 250));
        assert music.selectTrack(GameState.PLAYING, crowd) == GameMusic.Track.CALM;

        crowd.add(new PointFMonster(gp, 560, 250));
        assert music.selectTrack(GameState.PLAYING, crowd) == GameMusic.Track.BATTLE;

        // Drop to 3 alive -> stays BATTLE
        List<Monster> mid = crowd.subList(0, 3);
        assert music.selectTrack(GameState.PLAYING, mid) == GameMusic.Track.BATTLE;

        // Drop to 2 alive -> returns to CALM
        List<Monster> few = crowd.subList(0, 2);
        assert music.selectTrack(GameState.PLAYING, few) == GameMusic.Track.CALM;

        // Boss tracks
        assert music.selectTrack(GameState.PLAYING, List.of(new IceBearBoss(gp, 700, 230)))
                == GameMusic.Track.ICE;
        assert music.selectTrack(GameState.PLAYING, List.of(new CalculusBookBoss(gp, 700, 220)))
                == GameMusic.Track.CALCULUS;
        assert music.selectTrack(GameState.PLAYING, List.of(new ChronosOverlordBoss(gp, 700, 195)))
                == GameMusic.Track.CHRONOS;
        assert music.selectTrack(GameState.PLAYING, List.of(new TouhouBoss(gp, 700, 210, false)))
                == GameMusic.Track.TOUHOU;
        assert music.selectTrack(GameState.PLAYING, List.of(new BulletHellBoss(gp, 700, 240)))
                == GameMusic.Track.BOSS;

        // Named boss takes precedence even if a generic BulletHellBoss guard is earlier in the list
        assert music.selectTrack(GameState.PLAYING, List.of(
                new BulletHellBoss(gp, 680, 180),
                new ChronosOverlordBoss(gp, 740, 195))) == GameMusic.Track.CHRONOS;

        // Workshop overrides battle music with CALM
        assert music.selectTrack(GameState.WORKSHOP, crowd) == GameMusic.Track.CALM;

        // GAME_OVER resets crowded hysteresis
        assert music.selectTrack(GameState.PLAYING, crowd) == GameMusic.Track.BATTLE;
        assert music.selectTrack(GameState.GAME_OVER, List.of()) == GameMusic.Track.SILENCE;
        assert music.selectTrack(GameState.PLAYING, mid) == GameMusic.Track.CALM;
    }

    private static void verifyMusicVolumeMath() {
        float minDb = -80f;
        float maxDb = 6f;

        assert Math.abs(GameMusic.computeGainDb(GameMusic.Track.MENU, 1.0f, minDb, maxDb) - (-17f)) < 0.01f;
        assert Math.abs(GameMusic.computeGainDb(GameMusic.Track.CALM, 1.0f, minDb, maxDb) - (-3f)) < 0.01f;
        assert Math.abs(GameMusic.computeGainDb(GameMusic.Track.CHRONOS, 1.0f, minDb, maxDb) - (-6f)) < 0.01f;

        // Half volume drops ~6.02 dB
        float calmHalf = GameMusic.computeGainDb(GameMusic.Track.CALM, 0.5f, minDb, maxDb);
        assert Math.abs(calmHalf - (-3f - 6.02f)) < 0.05f : "Expected ~-9.02 dB, got " + calmHalf;

        // Mute and SILENCE return minDb
        assert GameMusic.computeGainDb(GameMusic.Track.BATTLE, 0f, minDb, maxDb) == minDb;
        assert GameMusic.computeGainDb(GameMusic.Track.SILENCE, 1f, minDb, maxDb) == minDb;
    }
}
