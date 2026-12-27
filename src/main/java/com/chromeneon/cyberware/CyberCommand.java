package com.chromeneon.cyberware;

import net.minecraft.commands.CommandPermissionLevels;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.IntegerArgument;
import net.minecraft.network.chat.Component;
import net.minecraftforge.event.RegisterCommandsEvent;

/** /cyberware humanity 15 and /cyberware refresh, for testing. Needs cheats. */
public final class CyberCommand {
    public static void listen() {
        RegisterCommandsEvent.BUS.addListener((RegisterCommandsEvent event) -> event.getDispatcher().register(
                Commands.literal("cyberware").requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS))
                        .then(Commands.literal("humanity").then(Commands.argument("amount", IntegerArgument.integer(0, Stats.FULL_HUMANITY)).executes(context -> {
                            var player = context.getSource().getPlayerOrException();
                            var body = Cyberware.of(player);
                            body.changeHumanity(player, IntegerArgument.getInteger(context, "amount") - body.humanity);
                            context.getSource().sendSuccess(() -> Component.translatable("commands.chromeneon.humanity", Math.round(body.humanity), body.limit()), false);
                            return (int) body.humanity;
                        })))
                        .then(Commands.literal("skills").then(Commands.argument("level", IntegerArgument.integer(1, Skills.MOST_LEVEL)).then(Commands.argument("rank", IntegerArgument.integer(0, Skill.MOST)).executes(context -> {
                            var player = context.getSource().getPlayerOrException();
                            Cyberware.of(player).skills.set(player, IntegerArgument.getInteger(context, "level"), IntegerArgument.getInteger(context, "rank"));
                            context.getSource().sendSuccess(() -> Component.translatable("commands.chromeneon.skills", IntegerArgument.getInteger(context, "level"), IntegerArgument.getInteger(context, "rank")), false);
                            return 1;
                        }))))
                        .then(Commands.literal("ashwing").then(Commands.argument("level", IntegerArgument.integer(1, Guest.MOST)).executes(context -> {
                            var player = context.getSource().getPlayerOrException();
                            Cyberware.of(player).guest.know(player, IntegerArgument.getInteger(context, "level"));
                            context.getSource().sendSuccess(() -> Component.translatable("commands.chromeneon.ashwing", IntegerArgument.getInteger(context, "level")), false);
                            return 1;
                        })))
                        .then(Commands.literal("refresh").executes(context -> {
                            var player = context.getSource().getPlayerOrException();
                            Cyberware.of(player).refresh(player);
                            context.getSource().sendSuccess(() -> Component.translatable("commands.chromeneon.refresh"), false);
                            return 1;
                        }))));
    }

    private CyberCommand() {}
}
