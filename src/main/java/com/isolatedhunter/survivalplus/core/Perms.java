package com.isolatedhunter.survivalplus.core;

import com.isolatedhunter.survivalplus.SurvivalPlus;
import net.fabricmc.fabric.api.permission.v1.PermissionContextOwner;
import net.minecraft.resources.Identifier;
import net.minecraft.server.permissions.PermissionLevel;

/**
 * Permission checks. Nodes look like "survivalplus.home". Permission mods (e.g. LuckPerms) can grant or deny
 * them; without one, "everyone" nodes are allowed for all players and "op" nodes need operator level 2.
 */
public final class Perms {

    private Perms() {}

    public static boolean everyone(PermissionContextOwner who, String node) {
        return who.checkPermission(id(node), PermissionLevel.ALL);
    }

    public static boolean op(PermissionContextOwner who, String node) {
        return who.checkPermission(id(node), PermissionLevel.GAMEMASTERS);
    }

    private static Identifier id(String node) {
        return Identifier.fromNamespaceAndPath(SurvivalPlus.MOD_ID, node);
    }
}
