import React, { useState } from 'react';
import { Link, useLocation, useNavigate } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';

export default function LoginPage() {
  const { login, loading } = useAuth();
  const [emailOrUsername, setEmailOrUsername] = useState('');
  const [password, setPassword] = useState('');
  const [error, setError] = useState('');
  const navigate = useNavigate();
  const location = useLocation();

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    try {
      await login(emailOrUsername, password);
      const target = location.state?.from || '/dashboard';
      navigate(target, { replace: true });
    } catch (err) {
      setError(err.response?.data?.message || 'Login failed. Check your credentials.');
    }
  };

  const fillDemoUser = () => {
    setEmailOrUsername('demo@statesync.dev');
    setPassword('Password123!');
  };

  return (
    <div className="ss-auth-bg">
      <div className="card shadow-lg border-0 rounded-4" style={{ maxWidth: 440, width: '100%' }}>
        <div className="card-body p-4 p-md-5">
          <div className="text-center mb-4">
            <div className="bg-primary text-white rounded-3 d-inline-flex p-3 mb-3">
              <i className="bi bi-layers-half fs-3"></i>
            </div>
            <h3 className="fw-bold mb-1">StateSync Web</h3>
            <p className="text-muted small mb-0">Sign in to resume your exact workflow on this device</p>
          </div>

          {error && <div className="alert alert-danger py-2 small">{error}</div>}

          <form onSubmit={handleSubmit}>
            <div className="mb-3">
              <label className="form-label fw-semibold small">Email or Username</label>
              <input
                type="text"
                className="form-control"
                placeholder="demo@statesync.dev"
                value={emailOrUsername}
                onChange={(e) => setEmailOrUsername(e.target.value)}
                required
              />
            </div>

            <div className="mb-3">
              <label className="form-label fw-semibold small">Password</label>
              <input
                type="password"
                className="form-control"
                placeholder="Enter password"
                value={password}
                onChange={(e) => setPassword(e.target.value)}
                required
              />
            </div>

            <button type="submit" className="btn btn-primary w-100 py-2 fw-semibold" disabled={loading}>
              {loading ? 'Signing in...' : 'Sign In & Sync Device'}
            </button>
          </form>

          <div className="mt-3 p-3 bg-light rounded-3 border">
            <div className="d-flex justify-content-between align-items-center">
              <div className="small">
                <div className="fw-semibold">Demo Account</div>
                <div className="text-muted">demo@statesync.dev / Password123!</div>
              </div>
              <button type="button" className="btn btn-sm btn-outline-primary" onClick={fillDemoUser}>
                Use Demo
              </button>
            </div>
          </div>

          <div className="text-center mt-4 small">
            New to StateSync? <Link to="/register" className="fw-semibold text-decoration-none">Create an account</Link>
          </div>
        </div>
      </div>
    </div>
  );
}
