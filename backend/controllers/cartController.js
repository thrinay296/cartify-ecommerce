const Cart = require('../models/Cart');
const Product = require('../models/Product');

// @route GET /api/cart
// Returns the logged-in user's saved server-side cart (used to sync across devices)
const getCart = async (req, res) => {
  try {
    let cart = await Cart.findOne({ user: req.user._id });
    if (!cart) cart = await Cart.create({ user: req.user._id, items: [] });
    res.json(cart);
  } catch (err) {
    res.status(500).json({ message: 'Error fetching cart', error: err.message });
  }
};

// @route PUT /api/cart
// Body: { items: [{ product, quantity }] } — replaces the whole cart
// This is called by the frontend to sync localStorage cart to the server on login/checkout
const syncCart = async (req, res) => {
  try {
    const { items } = req.body;
    if (!Array.isArray(items)) {
      return res.status(400).json({ message: 'items must be an array' });
    }

    const resolvedItems = [];
    for (const item of items) {
      const product = await Product.findById(item.product);
      if (!product) continue;
      resolvedItems.push({
        product: product._id,
        name: product.name,
        price: product.price,
        image: product.images[0] || '',
        quantity: item.quantity
      });
    }

    const cart = await Cart.findOneAndUpdate(
      { user: req.user._id },
      { items: resolvedItems },
      { new: true, upsert: true }
    );

    res.json(cart);
  } catch (err) {
    res.status(500).json({ message: 'Error syncing cart', error: err.message });
  }
};

// @route DELETE /api/cart
const clearCart = async (req, res) => {
  try {
    await Cart.findOneAndUpdate({ user: req.user._id }, { items: [] }, { upsert: true });
    res.json({ message: 'Cart cleared' });
  } catch (err) {
    res.status(500).json({ message: 'Error clearing cart', error: err.message });
  }
};

module.exports = { getCart, syncCart, clearCart };
