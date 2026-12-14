package model.roles;

import model.enums.ActionType;
import model.enums.Faction;
import model.enums.RoleType;

public class VillagerRole extends Role {

    public VillagerRole() {
        super(RoleType.VILLAGER, Faction.HERO);
    }

    @Override
    public ActionType getNightAction() {
        return ActionType.NONE;
    }
}