package org.example;

sealed interface DeviceEvent {
    record Ack() implements DeviceEvent {}
    record Nack() implements DeviceEvent {}
    record Checksum(int value) implements DeviceEvent {}
}
