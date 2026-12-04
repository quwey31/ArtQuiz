package quiz;

public class ArtworkServiceApi {
    // Единственный экземпляр API на всё приложение
    private final ArtworkApi api;

    public ArtworkServiceApi() {
        this.api = new ArtworkApi();
    }

    public Artwork getRandomArtwork() {
        return api.getRandomArtwork();
    }
}
