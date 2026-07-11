const Order = require('../models/Order');
const Product = require('../models/Product');
const Coupon = require('../models/Coupon');

// @route POST /api/orders
// Body: { items: [{ product, quantity }], shippingAddress, paymentMethod, couponCode }
const createOrder = async (req, res) => {
  try {
    const { items, shippingAddress, paymentMethod, couponCode } = req.body;

    if (!items || items.length === 0) {
      return res.status(400).json({ message: 'Order must contain at least one item' });
    }
    if (!shippingAddress || !shippingAddress.fullName || !shippingAddress.line1) {
      return res.status(400).json({ message: 'A valid shipping address is required' });
    }

    const order_items = [];
    let itemsPrice = 0;

    for (const item of items) {
      const product = await Product.findById(item.product);
      if (!product) {
        return res.status(404).json({ message: `Product not found: ${item.product}` });
      }
      if (product.stock < item.quantity) {
        return res.status(400).json({ message: `Not enough stock for "${product.name}". Available: ${product.stock}` });
      }

      order_items.push({
        product: product._id,
        name: product.name,
        image: product.images[0] || '',
        price: product.price,
        quantity: item.quantity
      });
      itemsPrice += product.price * item.quantity;

      product.stock -= item.quantity;
      product.stock_logs.push({ change: -item.quantity, reason: 'sale' });
      await product.save();
    }

    // apply coupon if provided
    let discountAmount = 0;
    let appliedCode = null;
    if (couponCode) {
      const coupon = await Coupon.findOne({ code: couponCode.toUpperCase(), isActive: true });
      if (coupon && (!coupon.expiresAt || coupon.expiresAt > new Date()) && itemsPrice >= coupon.minOrderAmount) {
        discountAmount = coupon.discountType === 'percentage'
          ? (itemsPrice * coupon.discountValue) / 100
          : coupon.discountValue;
        discountAmount = Math.min(discountAmount, itemsPrice);
        appliedCode = coupon.code;
        coupon.timesUsed += 1;
        await coupon.save();
      }
    }

    const shippingPrice = itemsPrice >= 55 ? 0 : 5.99;
    const totalPrice = Math.max(0, itemsPrice - discountAmount + shippingPrice);

    const order = await Order.create({
      user: req.user._id,
      order_items,
      shippingAddress,
      coupon: { code: appliedCode, discountAmount },
      itemsPrice,
      shippingPrice,
      totalPrice,
      payment: { method: paymentMethod || 'cod', status: paymentMethod === 'cod' ? 'pending' : 'paid' },
      status: 'pending',
      status_history: [{ status: 'pending', note: 'Order placed' }]
    });

    res.status(201).json(order);
  } catch (err) {
    res.status(500).json({ message: 'Error creating order', error: err.message });
  }
};

// @route GET /api/orders/mine
const getMyOrders = async (req, res) => {
  try {
    const orders = await Order.find({ user: req.user._id }).sort({ createdAt: -1 });
    res.json(orders);
  } catch (err) {
    res.status(500).json({ message: 'Error fetching orders', error: err.message });
  }
};

// @route GET /api/orders/:id
const getOrderById = async (req, res) => {
  try {
    const order = await Order.findById(req.params.id);
    if (!order) return res.status(404).json({ message: 'Order not found' });

    const isOwner = order.user.toString() === req.user._id.toString();
    if (!isOwner && req.user.role !== 'admin') {
      return res.status(403).json({ message: 'Not authorized to view this order' });
    }

    res.json(order);
  } catch (err) {
    res.status(500).json({ message: 'Error fetching order', error: err.message });
  }
};

// @route GET /api/orders (admin) — all orders
const getAllOrders = async (req, res) => {
  try {
    const orders = await Order.find().populate('user', 'name email').sort({ createdAt: -1 });
    res.json(orders);
  } catch (err) {
    res.status(500).json({ message: 'Error fetching orders', error: err.message });
  }
};

// @route PUT /api/orders/:id/status (admin)
const updateOrderStatus = async (req, res) => {
  try {
    const { status, note } = req.body;
    const order = await Order.findById(req.params.id);
    if (!order) return res.status(404).json({ message: 'Order not found' });

    order.status = status;
    order.status_history.push({ status, note: note || '' });
    await order.save();

    res.json(order);
  } catch (err) {
    res.status(500).json({ message: 'Error updating order status', error: err.message });
  }
};

module.exports = { createOrder, getMyOrders, getOrderById, getAllOrders, updateOrderStatus };
