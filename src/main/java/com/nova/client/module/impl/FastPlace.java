package com.nova.client.module.impl;

import com.nova.client.module.Category;
import com.nova.client.module.Module;
import com.nova.client.setting.NumberSetting;

/** FastPlace module added to NovaClient. */
public final class FastPlace extends Module {
    public final NumberSetting cps;

    public FastPlace() {
        super("FastPlace", Category.MOVEMENT, "Adjusts the item-use cooldown");
        this.cps = add(new NumberSetting("CPS", 10.0, 1.0, 30.0, 1.0));
    }

    public int getCps() {
        return Math.max(1, Math.min(30, cps.getI()));
    }
}
