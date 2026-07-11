const Coupon = require('../models/Coupon');

// @route POST /api/coupons/validate
// Body: { code, orderTotal }
const validateCoupon = async (req, res) => {
  try {
    const { code, orderTotal } = req.body;
    const coupon = await Coupon.findOne({ code: code.toUpperCase(), isActive: true });

    if (!coupon) return res.status(404).json({ message: 'Invalid coupon code' });
    if (coupon.expiresAt && coupon.expiresAt < new Date()) {
      return res.status(400).json({ message: 'This coupon has expired' });
    }
    if (coupon.usageLimit && coupon.timesUsed >= coupon.usageLimit) {
      return res.status(400).json({ message: 'This coupon has reached its usage limit' });
    }
    if (orderTotal < coupon.minOrderAmount) {
      return res.status(400).json({ message: `Minimum order amount is $${coupon.minOrderAmount}` });
    }

    const discountAmount = coupon.discountType === 'percentage'
      ? (orderTotal * coupon.discountValue) / 100
      : coupon.discountValue;

    res.json({ valid: true, code: coupon.code, discountAmount: Math.min(discountAmount, orderTotal) });
  } catch (err) {
    res.status(500).json({ message: 'Error validating coupon', error: err.message });
  }
};

// @route GET /api/coupons (admin)
const getCoupons = async (req, res) => {
  try {
    const coupons = await Coupon.find().sort({ createdAt: -1 });
    res.json(coupons);
  } catch (err) {
    res.status(500).json({ message: 'Error fetching coupons', error: err.message });
  }
};

// @route POST /api/coupons (admin)
const createCoupon = async (req, res) => {
  try {
    const coupon = await Coupon.create(req.body);
    res.status(201).json(coupon);
  } catch (err) {
    if (err.code === 11000) {
      return res.status(409).json({ message: 'A coupon with this code already exists' });
    }
    res.status(500).json({ message: 'Error creating coupon', error: err.message });
  }
};

// @route PUT /api/coupons/:id (admin)
const updateCoupon = async (req, res) => {
  try {
    const coupon = await Coupon.findByIdAndUpdate(req.params.id, req.body, { new: true });
    if (!coupon) return res.status(404).json({ message: 'Coupon not found' });
    res.json(coupon);
  } catch (err) {
    res.status(500).json({ message: 'Error updating coupon', error: err.message });
  }
};

// @route DELETE /api/coupons/:id (admin)
const deleteCoupon = async (req, res) => {
  try {
    const coupon = await Coupon.findByIdAndDelete(req.params.id);
    if (!coupon) return res.status(404).json({ message: 'Coupon not found' });
    res.json({ message: 'Coupon deleted' });
  } catch (err) {
    res.status(500).json({ message: 'Error deleting coupon', error: err.message });
  }
};

module.exports = { validateCoupon, getCoupons, createCoupon, updateCoupon, deleteCoupon };
