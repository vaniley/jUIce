package dev.juicemod.client.transition;

public interface ScreenArrivalTarget {
    void juice$setArrival(ScreenArrival arrival);

    default void juice$setContainerArrival(ContainerArrival arrival) {
    }
}
