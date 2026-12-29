package otus.api;

import otus.api.model.SensorData;

public interface SensorsDataServer {
    void onReceive(SensorData sensorData);
}
