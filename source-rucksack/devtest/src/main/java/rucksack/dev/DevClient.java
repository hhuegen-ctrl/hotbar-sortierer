package rucksack.dev;

import net.fabricmc.api.ClientModInitializer;
import rucksack.CoreClient;

public class DevClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        CoreClient.init();
    }
}
