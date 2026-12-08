package ke.ndagani.dao;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import ke.ndagani.model.Product;

/** Data access for the products table. */
public interface ProductDao {
    /**
     * Lists the whole catalogue.
     *
     * @return all products ordered by name
     * @throws DaoException on database failure
     */
    List<Product> findAll() throws DaoException;

    /**
     * Searches by name or category (case-insensitive, partial match).
     *
     * @param term the text to look for; blank returns everything
     * @return matching products ordered by name
     * @throws DaoException on database failure
     */
    List<Product> search(String term) throws DaoException;

    /**
     * Finds one product.
     *
     * @param productId the product id
     * @return the product, or empty if it does not exist
     * @throws DaoException on database failure
     */
    Optional<Product> findById(int productId) throws DaoException;

    /**
     * Adds a product.
     *
     * @param product the product (its productId is ignored)
     * @return the generated product_id
     * @throws DaoException on database failure
     */
    int insert(Product product) throws DaoException;

    /**
     * Updates name, category, price, stock and reorder level of an existing product.
     *
     * @param product the product carrying its productId
     * @throws DaoException on database failure or if the product no longer exists
     */
    void update(Product product) throws DaoException;

    /**
     * Deletes a product that has never been sold.
     *
     * @param productId the product id
     * @throws DaoException on database failure, or if the product appears in past sales
     */
    void delete(int productId) throws DaoException;

    /**
     * Changes only the price of a product (used when applying head-office price updates).
     *
     * @param productId the product id
     * @param newPrice  the new unit price
     * @return true if a product was updated, false if the id does not exist
     * @throws DaoException on database failure
     */
    boolean updatePrice(int productId, BigDecimal newPrice) throws DaoException;
}
