package tech.dcluttr.main.model;


import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Darkstore {
    private String storeId;
    private double lat;
    private double lon;

    // For Instamart
    private String secondaryStoreId;
}
