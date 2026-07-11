const Return = require('../models/Return');
const Order = require('../models/Order');

// @route POST /api/returns
// Body: { order, orderItemId, reason, comment }
const createReturn = async (req, res) => {
  try {
    const { order, orderItemId, reason, comment } = req.body;

    if (!order || !orderItemId || !reason) {
      return res.status(400).json({ message: 'order, orderItemId and reason are required' });
    }

    const foundOrder = await Order.findById(order);
    if (!foundOrder) return res.status(404).json({ message: 'Order not found' });
    if (foundOrder.user.toString() !== req.user._id.toString()) {
      return res.status(403).json({ message: 'Not authorized for this order' });
    }
    if (foundOrder.status !== 'delivered') {
      return res.status(400).json({ message: 'Only delivered orders can be returned' });
    }

    const returnRequest = await Return.create({
      order,
      orderItemId,
      user: req.user._id,
      reason,
      comment: comment || ''
    });

    res.status(201).json(returnRequest);
  } catch (err) {
    res.status(500).json({ message: 'Error creating return request', error: err.message });
  }
};

// @route GET /api/returns/mine
const getMyReturns = async (req, res) => {
  try {
    const returns = await Return.find({ user: req.user._id }).populate('order').sort({ createdAt: -1 });
    res.json(returns);
  } catch (err) {
    res.status(500).json({ message: 'Error fetching return requests', error: err.message });
  }
};

// @route GET /api/returns (admin) — all pending/queryable in one place
const getAllReturns = async (req, res) => {
  try {
    const { status } = req.query;
    const query = status ? { status } : {};
    const returns = await Return.find(query)
      .populate('order')
      .populate('user', 'name email')
      .sort({ createdAt: -1 });
    res.json(returns);
  } catch (err) {
    res.status(500).json({ message: 'Error fetching return requests', error: err.message });
  }
};

// @route PUT /api/returns/:id (admin)
const updateReturnStatus = async (req, res) => {
  try {
    const { status } = req.body;
    const returnRequest = await Return.findByIdAndUpdate(req.params.id, { status }, { new: true });
    if (!returnRequest) return res.status(404).json({ message: 'Return request not found' });
    res.json(returnRequest);
  } catch (err) {
    res.status(500).json({ message: 'Error updating return request', error: err.message });
  }
};

module.exports = { createReturn, getMyReturns, getAllReturns, updateReturnStatus };
