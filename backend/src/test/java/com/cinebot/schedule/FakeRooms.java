package com.cinebot.schedule;

import com.cinebot.cinema.application.RoomLayout;
import com.cinebot.cinema.application.RoomLayoutService;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Stand-in for the room layout port (task B2). */
public final class FakeRooms implements RoomLayoutService {

    private final Map<Long, RoomLayout> layouts = new ConcurrentHashMap<>();

    public void clear() {
        layouts.clear();
    }

    public void put(RoomLayout layout) {
        layouts.put(layout.roomId(), layout);
    }

    @Override
    public RoomLayout getLayout(long roomId) {
        RoomLayout layout = layouts.get(roomId);
        if (layout == null) {
            throw new IllegalArgumentException("room " + roomId);
        }
        return layout;
    }
}
