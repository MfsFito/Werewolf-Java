package model.roles;

import model.NightAction;
import model.NightState;
import model.Player;
import model.enums.ActionType;
import model.enums.Faction;
import model.enums.RoleType;

public abstract class Role {
    protected RoleType roleType;
    protected Faction faction;

    public Role(RoleType roleType, Faction faction) {
        this.roleType = roleType;
        this.faction = faction;
    }

    public RoleType getRoleType() {
        return roleType;
    }

    public Faction getFaction() {
        return faction;
    }

    public abstract ActionType getNightAction();

    public boolean canTargetSelf() {
        return false;
    }

    public boolean canRepeatConsecutiveTarget() {
        return true;
    }

    public boolean executeNightAction(NightState nightState, NightAction action, Player target) {
        return false;
    }

    public int onEliminated() {
        return -1;
    }

    public boolean inspect(Player target, int framerTargetId) {
        return false;
    }

    public void onNightEnd() {
    }
}
