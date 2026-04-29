package backend.academy.linktracker.bot.services;

import java.util.List;
import java.util.Map;
import java.util.ArrayList;
import java.util.concurrent.ConcurrentHashMap;

import backend.academy.linktracker.bot.dto.TrackData;
import backend.academy.linktracker.bot.dto.UserState;
import org.springframework.stereotype.Component;

@Component
public class UserStateService {

    private final Map<Long, UserState> states = new ConcurrentHashMap<>();
    private final Map<Long, TrackData> trackData = new ConcurrentHashMap<>();

    public UserState getUserState(long uid) {
        return states.getOrDefault(uid, UserState.FREE);
    }

    public void setUserState(long uid, UserState userState) {
        states.put(uid, userState);
    }

    public void updateInfo(long uid, String... userData) {
        if (userData.length < 1) return;

        if (!trackData.containsKey(uid)) {
            trackData.put(uid, new TrackData(userData[0], new ArrayList<>()));
        } else {
            trackData.get(uid).tags().addAll(List.of(userData));
        }
    }

    public void clear(long uid) {
        states.remove(uid);
        trackData.remove(uid);
    }

    public TrackData getTrackData(long uid) throws Exception {
        TrackData row = trackData.get(uid);
        
        if (row == null || row.url() == null || row.url().isBlank()) {
            throw new Exception("User input session is active and empty");
        }

        return row;
    }

}
