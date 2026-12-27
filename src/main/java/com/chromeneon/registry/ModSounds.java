package com.chromeneon.registry;

import com.chromeneon.ChromeNeon;
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** Every custom sound. The matching .ogg files are listed in assets/chromeneon/sounds.json. */
public final class ModSounds {
    public static final DeferredRegister<SoundEvent> SOUNDS =
            DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, ChromeNeon.MOD_ID);

    public static final RegistryObject<SoundEvent> DATASHARD_SCAN = sound("item.datashard.scan");
    public static final RegistryObject<SoundEvent> DATASHARD_LOCK = sound("item.datashard.lock");
    public static final RegistryObject<SoundEvent> DATASHARD_CLEAR = sound("item.datashard.clear");

    public static final RegistryObject<SoundEvent> BENCH_WORK = sound("block.tech_bench.work");
    public static final RegistryObject<SoundEvent> BENCH_DONE = sound("block.tech_bench.done");
    public static final RegistryObject<SoundEvent> CHAIR_SIT = sound("block.ripperdoc_chair.sit");
    public static final RegistryObject<SoundEvent> BIKE_HUM = sound("entity.bike.hum"), BIKE_START = sound("entity.bike.start"), BIKE_BOOST = sound("entity.bike.boost"), BIKE_CHARGE = sound("entity.bike.charge"), BIKE_HIT = sound("entity.bike.hit");
    public static final RegistryObject<SoundEvent> UI_CLICK = sound("ui.click");

    public static final RegistryObject<SoundEvent> SANDEVISTAN_START = sound("implant.sandevistan.start");
    public static final RegistryObject<SoundEvent> SANDEVISTAN_END = sound("implant.sandevistan.end");
    public static final RegistryObject<SoundEvent> IMPLANT_READY = sound("implant.ready");
    public static final RegistryObject<SoundEvent> OPTICS_ON = sound("implant.optics.on");
    public static final RegistryObject<SoundEvent> OPTICS_OFF = sound("implant.optics.off");
    public static final RegistryObject<SoundEvent> IMPLANT_FIT = sound("implant.fit");
    public static final RegistryObject<SoundEvent> IMPLANT_REMOVE = sound("implant.remove");
    public static final RegistryObject<SoundEvent> NEUROBLOCKER = sound("item.neuroblocker.use");
    public static final RegistryObject<SoundEvent> PSYCHOSIS = sound("humanity.psychosis");
    public static final RegistryObject<SoundEvent> GLITCH = sound("humanity.glitch");

    public static final RegistryObject<SoundEvent> TENDON_JUMP = sound("implant.tendons.jump");
    public static final RegistryObject<SoundEvent> GORILLA_PUNCH = sound("implant.gorilla.punch");
    public static final RegistryObject<SoundEvent> BLADES_OUT = sound("implant.mantis.out");
    public static final RegistryObject<SoundEvent> BLADES_IN = sound("implant.mantis.in");
    public static final RegistryObject<SoundEvent> MANTIS_CUT = sound("implant.mantis.cut");
    public static final RegistryObject<SoundEvent> MANTIS_LEAP = sound("implant.mantis.leap");

    public static final RegistryObject<SoundEvent> PISTOL_FIRE = sound("weapon.pistol.fire"), SHOTGUN_FIRE = sound("weapon.shotgun.fire"), SMART_FIRE = sound("weapon.smart_rifle.fire"), SMG_SHOT = sound("weapon.smg.fire"), REVOLVER_FIRE = sound("weapon.revolver.fire"), SNIPER_FIRE = sound("weapon.sniper.fire"), SILENCED_FIRE = sound("weapon.silenced");
    public static final RegistryObject<SoundEvent> BOLT = sound("weapon.bolt"), CYLINDER = sound("weapon.cylinder"), FIT_PART = sound("weapon.fit");
    public static final RegistryObject<SoundEvent> DRY_FIRE = sound("weapon.dry"), SMART_LOCK = sound("weapon.smart_rifle.lock");
    public static final RegistryObject<SoundEvent> MAG_OUT = sound("weapon.magazine.out"), MAG_IN = sound("weapon.magazine.in"), RACK = sound("weapon.rack"), SHELL_IN = sound("weapon.shell"), PUMP = sound("weapon.pump");
    public static final RegistryObject<SoundEvent> BULLET_HIT = sound("weapon.bullet.hit"), RICOCHET = sound("weapon.bullet.ricochet"), HIT_MARK = sound("weapon.hit"), HEADSHOT = sound("weapon.headshot");
    public static final RegistryObject<SoundEvent> KATANA_SWING = sound("weapon.katana.swing"), KATANA_CUT = sound("weapon.katana.cut"), KATANA_BLOCK = sound("weapon.katana.block"), KATANA_DEFLECT = sound("weapon.katana.deflect"), KATANA_DRAW = sound("weapon.katana.draw");

    public static final RegistryObject<SoundEvent> RAGE_START = sound("implant.berserk.start"), RAGE_END = sound("implant.berserk.end"), REVIVE = sound("implant.second_heart"), PUMP_BLOOD = sound("implant.blood_pump"), KILL_HEAL = sound("implant.heal_on_kill");
    public static final RegistryObject<SoundEvent> DODGE = sound("implant.kerenzikov"), ADRENALINE = sound("implant.adreno_trigger"), CAMO_ON = sound("implant.optical_camo.on"), CAMO_OFF = sound("implant.optical_camo.off"), SHOCK = sound("implant.shock_n_awe");
    public static final RegistryObject<SoundEvent> WIRE_SWING = sound("implant.monowire.swing"), WIRE_HIT = sound("implant.monowire.hit"), HIGH_JUMP = sound("implant.fortified_ankles");

    public static final RegistryObject<SoundEvent> CHROME_HURT = sound("mob.hurt"), GANGER_IDLE = sound("mob.ganger.idle"), GANGER_ALERT = sound("mob.ganger.alert"), GANGER_DEATH = sound("mob.ganger.death"), GANGER_LUNGE = sound("mob.ganger.lunge"), SMG_FIRE = sound("mob.ganger.fire");
    public static final RegistryObject<SoundEvent> DRONE_HUM = sound("mob.drone.hum"), DRONE_CHARGE = sound("mob.drone.charge"), DRONE_FIRE = sound("mob.drone.fire"), DRONE_HURT = sound("mob.drone.hurt"), DRONE_DOWN = sound("mob.drone.down"), DRONE_CRASH = sound("mob.drone.crash");
    public static final RegistryObject<SoundEvent> PSYCHO_IDLE = sound("mob.psycho.idle"), PSYCHO_ROAR = sound("mob.psycho.roar"), PSYCHO_SWING = sound("mob.psycho.swing"), PSYCHO_FIRE = sound("mob.psycho.fire"), PSYCHO_CHARGE = sound("mob.psycho.charge"), PSYCHO_PULSE = sound("mob.psycho.pulse"), PSYCHO_BREAK = sound("mob.psycho.break"), PSYCHO_SLAM = sound("mob.psycho.slam");
    public static final RegistryObject<SoundEvent> FIXER_HELLO = sound("mob.fixer.hello"), FIXER_IDLE = sound("mob.fixer.idle"), FIXER_DEAL = sound("mob.fixer.deal"), PHONE_CALL = sound("item.burner_phone.call");

    public static final RegistryObject<SoundEvent> JOB_DONE = sound("job.done"), HACK = sound("implant.cyberdeck.hack"), HACK_FAIL = sound("implant.cyberdeck.fail"), ROCKET_FIRE = sound("implant.launcher.fire"), ROCKET_BLAST = sound("implant.launcher.blast"), ICE = sound("implant.self_ice"), PLATING = sound("implant.nano_plating"),
            KILN_PUNCH = sound("implant.kiln.punch"), KILN_BLAST = sound("implant.kiln.blast"), AUGMENT_IN = sound("augment.in"), AUGMENT_OUT = sound("augment.out"), GENERATOR = sound("implant.microgenerator");
    public static final RegistryObject<SoundEvent> GRENADE_PIN = sound("weapon.grenade.pin"), GRENADE_BOUNCE = sound("weapon.grenade.bounce"), GRENADE_FLASH = sound("weapon.grenade.flash"), GRENADE_EMP = sound("weapon.grenade.emp"), GRENADE_FIRE = sound("weapon.grenade.fire"), GRENADE_SMOKE = sound("weapon.grenade.smoke"), GRENADE_SEEK = sound("weapon.grenade.seek"), INHALE = sound("item.inhale"), INJECT = sound("item.inject"), BOOST = sound("item.boost");
    public static final RegistryObject<SoundEvent> SKILL_UP = sound("skill.up"), CRED_UP = sound("skill.cred"), PERK = sound("skill.perk"), FINISHER = sound("perk.finisher"), OBLITERATE = sound("perk.obliterate"), BASH = sound("perk.bash"), SLIDE = sound("perk.slide"), BOLT_SHOT = sound("perk.bolt"), KNIFE_THROW = sound("weapon.knife.throw"), KNIFE_STICK = sound("weapon.knife.stick");
    public static final RegistryObject<SoundEvent> HACK_COMBAT = sound("hack.combat"), HACK_CONTROL = sound("hack.control"), HACK_COVERT = sound("hack.covert"), HACK_ULTIMATE = sound("hack.ultimate"), HACK_BLAST = sound("hack.blast"), HACK_BEEP = sound("hack.beep"), HACK_IN = sound("hack.in"), HACK_OUT = sound("hack.out"), HACK_PICK = sound("hack.pick");
    public static final RegistryObject<SoundEvent> GRIST_IDLE = sound("mob.grist.idle"), GRIST_DEATH = sound("mob.grist.death"), VESPER_IDLE = sound("mob.vesper.idle"), VESPER_DEATH = sound("mob.vesper.death"), KESSA_IDLE = sound("mob.kessa.idle"), KESSA_DEATH = sound("mob.kessa.death"),
            MATRON_IDLE = sound("mob.matron.idle"), MATRON_DEATH = sound("mob.matron.death"), QUAKE = sound("mob.keeper.quake"), MAGNET = sound("mob.keeper.magnet"), MARKED = sound("mob.keeper.marked"), MARK_BLAST = sound("mob.keeper.blast"), JOLT = sound("mob.keeper.jolt"), IAI = sound("mob.keeper.iai"), STANCE = sound("mob.keeper.stance"), SWEEP = sound("mob.keeper.sweep"), SHIELDED = sound("mob.keeper.shielded");
    public static final RegistryObject<SoundEvent> ROOK_IDLE = sound("mob.rook.idle"), ROOK_ARRIVES = sound("mob.rook.arrives"), ROOK_AIM = sound("mob.rook.aim"), ROOK_SHOT = sound("mob.rook.shot"), ROOK_CASTLE = sound("mob.rook.castle"), ROOK_SWAP = sound("mob.rook.swap"), ROOK_LANES = sound("mob.rook.lanes"), ROOK_DEATH = sound("mob.rook.death");

    public static final RegistryObject<SoundEvent> GUEST_ENTER = sound("guest.enter"), GUEST_LEAVE = sound("guest.leave"), GUEST_SPARK = sound("guest.spark"), GUEST_OVERDRIVE = sound("guest.overdrive"), GUEST_PULL = sound("guest.pull"), GUEST_SLAM = sound("guest.slam"), GUEST_THROW = sound("guest.throw"), GUEST_CLANG = sound("guest.clang"), GUEST_CUT = sound("guest.cut"), GUEST_TAKEOVER = sound("guest.takeover"), GUEST_BUILD = sound("guest.build"), GUEST_VOICE = sound("guest.voice");

    private static RegistryObject<SoundEvent> sound(String name) {
        return SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(ChromeNeon.id(name)));
    }

    private ModSounds() {}
}
