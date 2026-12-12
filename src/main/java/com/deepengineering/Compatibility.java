package com.deepengineering;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import team.reborn.energy.api.EnergyStorage;
final class Compatibility {
    private Compatibility(){}
    static void register(){
        FluidStorage.SIDED.registerForBlockEntity((e, side)->e.isTank()?e.tankStorage:null,DeepEngineering.UTILITY_TYPE);
        EnergyStorage.SIDED.registerForBlockEntity((e, side)->e.externalEnergy(),DeepEngineering.MACHINE_TYPE);
        EnergyStorage.SIDED.registerForBlockEntity((e, side)->e.isQuarry()?e.externalEnergy():null,DeepEngineering.INDUSTRY_TYPE);
        EnergyStorage.SIDED.registerForBlockEntity((e, side)->e.isTank()?null:e.externalEnergy(),DeepEngineering.UTILITY_TYPE);
    }
}
