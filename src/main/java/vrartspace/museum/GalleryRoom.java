package vrartspace.museum;

/**
 * Represents an exhibition gallery room in the 3D museum.
 */
public class GalleryRoom {

    private int roomId;
    private String roomName;
    private String description;
    private String roomType;
    private String musicPath;

    public GalleryRoom() {
    }

    public GalleryRoom(int roomId, String roomName, String description, String roomType, String musicPath) {
        this.roomId = roomId;
        this.roomName = roomName;
        this.description = description;
        this.roomType = roomType;
        this.musicPath = musicPath;
    }

    public int getRoomId() {
        return roomId;
    }

    public void setRoomId(int roomId) {
        this.roomId = roomId;
    }

    public String getRoomName() {
        return roomName;
    }

    public void setRoomName(String roomName) {
        this.roomName = roomName;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getRoomType() {
        return roomType;
    }

    public void setRoomType(String roomType) {
        this.roomType = roomType;
    }

    public String getMusicPath() {
        return musicPath;
    }

    public void setMusicPath(String musicPath) {
        this.musicPath = musicPath;
    }

    @Override
    public String toString() {
        return roomName;
    }
}
