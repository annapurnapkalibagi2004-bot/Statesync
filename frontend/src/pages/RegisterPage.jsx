import React, { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';

export default function RegisterPage() {
  const { register, loading } = useAuth();
  const [form, setForm] = useState({
    fullName: '',
    username: '',
    email: '',
    password: '',
    confirmPassword: '',
  });
  const [error, setError] = useState('');
  const navigate = useNavigate();

  const handleChange = (field) => (e) => {
    setForm((prev) => ({ ...prev, [field]: e.target.value }));
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    if (form.password !== form.confirmPassword) {
      setError('Passwords do not match.');
      return;
    }
    try {
      await register({
        fullName: form.fullName,
        username: form.username,
        email: form.email,
        password: form.password,
      });
      navigate('/dashboard', { replace: true });
    } catch (err) {
      setError(err.response?.data?.message || 'Registration failed.');
    }
  };

  return (
    <div className="ss-auth-bg">
      <div className="card shadow-lg border-0 rounded-4" style={{ maxWidth: 480, width: '100%' }}>
        <div className="card-body p-4 p-md-5">
          <div className="text-center mb-4">
            <div className="bg-primary text-white rounded-3 d-inline-flex p-3 mb-3">
              <i className="bi bi-person-plus-fill fs-3"></i>
            </div>
            <h3 className="fw-bold mb-1">Create Your Account</h3>
            <p className="text-muted small mb-0">Start building workflows that never lose their state</p>
          </div>

          {error && <div className="alert alert-danger py-2 small">{error}</div>}

          <form onSubmit={handleSubmit}>
            <div className="mb-3">
              <label className="form-label fw-semibold small">Full Name</label>
              <input
                type="text"
                className="form-control"
                placeholder="Rishi Sharma"
                value={form.fullName}
                onChange={handleChange('fullName')}
                required
              />
            </div>

            <div className="row">
              <div className="col-md-6 mb-3">
                <label className="form-label fw-semibold small">Username</label>
                <input
                  type="text"
                  className="form-control"
                  placeholder="rishi_dev"
                  value={form.username}
                  onChange={handleChange('username')}
                  required
                  minLength={3}
                />
              </div>
              <div className="col-md-6 mb-3">
                <label className="form-label fw-semibold small">Email</label>
                <input
                  type="email"
                  className="form-control"
                  placeholder="rishi@example.com"
                  value={form.email}
                  onChange={handleChange('email')}
                  required
                />
              </div>
            </div>

            <div className="row">
              <div className="col-md-6 mb-3">
                <label className="form-label fw-semibold small">Password</label>
                <input
                  type="password"
                  className="form-control"
                  placeholder="Min 6 characters"
                  value={form.password}
                  onChange={handleChange('password')}
                  required
                  minLength={6}
                />
              </div>
              <div className="col-md-6 mb-3">
                <label className="form-label fw-semibold small">Confirm Password</label>
                <input
                  type="password"
                  className="form-control"
                  placeholder="Repeat password"
                  value={form.confirmPassword}
                  onChange={handleChange('confirmPassword')}
                  required
                />
              </div>
            </div>

            <button type="submit" className="btn btn-primary w-100 py-2 fw-semibold mt-2" disabled={loading}>
              {loading ? 'Creating account...' : 'Create Account'}
            </button>
          </form>

          <div className="text-center mt-4 small">
            Already registered? <Link to="/login" className="fw-semibold text-decoration-none">Sign in here</Link>
          </div>
        </div>
      </div>
    </div>
  );
}
