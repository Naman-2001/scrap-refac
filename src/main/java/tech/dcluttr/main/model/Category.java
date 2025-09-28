package tech.dcluttr.main.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Category {
    private String l1CategoryId;
    private String l2CategoryId;

    private String l1CategoryName;
    private String l2CategoryName;

    // Required for Instamart
    private String type;
}