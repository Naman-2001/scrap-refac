package tech.dcluttr.main.workflow.model;


import tech.dcluttr.main.model.Darkstore;

import java.util.List;

/**
 * Container class for scraping data sources.
 * Holds the dark stores and data items (categories or keywords) needed for scraping.
 * 
 * Generic type T can be Category, Keyword, or any future data type.
 */
public class ScrapingDataSources<T> {
    
    private final List<Darkstore> Darkstores;
    private final List<T> dataItems;
    
    public ScrapingDataSources(List<Darkstore> Darkstores, List<T> dataItems) {
        this.Darkstores = Darkstores;
        this.dataItems = dataItems;
    }
    
    /**
     * @return List of dark stores for scraping
     */
    public List<Darkstore> getDarkstores() {
        return Darkstores;
    }
    
    /**
     * @return List of data items (categories or keywords)
     */
    public List<T> getDataItems() {
        return dataItems;
    }
    
    /**
     * @return Total number of possible store-data combinations
     */
    public int getTotalCombinations() {
        return Darkstores.size() * dataItems.size();
    }
    
    /**
     * @return True if both dark stores and data items are available
     */
    public boolean isValid() {
        return Darkstores != null && !Darkstores.isEmpty() && 
               dataItems != null && !dataItems.isEmpty();
    }
    
    @Override
    public String toString() {
        return String.format("ScrapingDataSources{Darkstores=%d, dataItems=%d, totalCombinations=%d}", 
                           Darkstores.size(), dataItems.size(), getTotalCombinations());
    }
}
