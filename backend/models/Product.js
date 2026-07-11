const mongoose = require('mongoose');

const stockLogSchema = new mongoose.Schema({
  change: Number,          // +10 restock, -1 sale, etc.
  reason: String,          // 'restock', 'sale', 'return', 'manual-adjustment'
  date: { type: Date, default: Date.now }
}, { _id: false });

const productSchema = new mongoose.Schema({
  name: { type: String, required: true, trim: true },
  description: { type: String, default: '' },
  price: { type: Number, required: true, min: 0 },
  compareAtPrice: { type: Number, default: null }, // "was" price for discounts
  category: { type: mongoose.Schema.Types.ObjectId, ref: 'Category', required: true },
  images: [{ type: String }],
  stock: { type: Number, required: true, default: 0, min: 0 },
  stock_logs: [stockLogSchema],
  rating: { type: Number, default: 0 },
  numReviews: { type: Number, default: 0 },
  isFeatured: { type: Boolean, default: false },
  isActive: { type: Boolean, default: true }
}, { timestamps: true });

productSchema.index({ name: 'text', description: 'text' });

module.exports = mongoose.model('Product', productSchema);
