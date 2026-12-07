package com.amanai.service

import com.amanai.data.GlobalSafetyState
import com.google.android.gms.wearable.DataEventBuffer
import com.google.android.gms.wearable.DataMapItem
import com.google.android.gms.wearable.WearableListenerService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch


class AmanWearableListenerService : WearableListenerService() {

    override fun onDataChanged(dataEvents: DataEventBuffer) {
        val wearableManager = com.amanai.data.wearable.WearableManager.getInstance(applicationContext)
        if (wearableManager.isSimulationActive.value) {
            return
        }
        dataEvents.forEach { event ->
            if (event.dataItem.uri.path == "/health/metrics") {
                val dataMap = DataMapItem.fromDataItem(event.dataItem).dataMap
                val bpm = dataMap.getInt("bpm", -1)
                val temp = dataMap.getFloat("temp", -1f)

                if (bpm != -1 || temp != -1f) {
                    CoroutineScope(Dispatchers.IO).launch {
                        if (bpm != -1) {
                            GlobalSafetyState.updateHeartRate(bpm)
                        }
                        if (temp != -1f) {
                            GlobalSafetyState.updateTemperature(temp)
                        }
                    }
                }

            }
        }
    }
}
