import React, { useState } from 'react';
import './AuthPage.css';
import { authApi, setToken } from '../../api/client';

function AuthPage({ onLoginSuccess }) {
  const [authMode, setAuthMode] = useState('login'); // 'login' | 'register'
  const [loginEmail, setLoginEmail] = useState('');
  const [loginPassword, setLoginPassword] = useState('');
  const [authError, setAuthError] = useState('');
  const [authSuccess, setAuthSuccess] = useState('');
  const [submitting, setSubmitting] = useState(false);

  const [regForm, setRegForm] = useState({
    name: '',
    email: '',
    contact: '',
    address: '',
    password: '',
  });

  const handleLoginSubmit = async (e) => {
    e.preventDefault();
    setAuthError('');
    setAuthSuccess('');
    setSubmitting(true);

    try {
      const response = await authApi.login(loginEmail.trim(), loginPassword);
      setToken(response.token || response.accessToken);
      setLoginEmail('');
      setLoginPassword('');
      onLoginSuccess(response.user);
    } catch (err) {
      setAuthError(
        err.message || 'Invalid Email ID or Password. Please check and try again.'
      );
    } finally {
      setSubmitting(false);
    }
  };

  const handleRegisterSubmit = async (e) => {
    e.preventDefault();
    setAuthError('');
    setAuthSuccess('');

    const cleanName = regForm.name.trim();
    const cleanEmail = regForm.email.trim();
    const cleanDigits = regForm.contact.replace(/\D/g, '');
    const cleanAddress = regForm.address.trim();

    if (!cleanName || !cleanEmail || !cleanDigits || !cleanAddress || !regForm.password) {
      setAuthError('All fields are required for citizen registration.');
      return;
    }

    const emailRegex = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;
    if (!emailRegex.test(cleanEmail)) {
      setAuthError('Please enter a valid Email ID.');
      return;
    }

    if (cleanDigits.length !== 10) {
      setAuthError('Please enter a valid 10-digit Indian mobile number after +91.');
      return;
    }

    if (regForm.password.length < 8) {
      setAuthError('Password must be at least 8 characters long.');
      return;
    }

    setSubmitting(true);
    try {
      const res = await authApi.register({
        name: cleanName,
        email: cleanEmail,
        contact: `+91${cleanDigits}`,
        address: cleanAddress,
        password: regForm.password,
      });

      setRegForm({ name: '', email: '', contact: '', address: '', password: '' });
      setAuthMode('login');
      setAuthSuccess(
        res.message ||
          `Registration successful (+91${cleanDigits})! Please sign in with your Email ID and Password.`
      );
    } catch (err) {
      setAuthError(err.message || 'Registration failed. Please try again.');
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <main id="main-content" className="auth-page-wrapper">
      <div className="container auth-container">
        <div className="auth-card">
          <div className="auth-tabs">
            <button
              type="button"
              className={`auth-tab-btn ${authMode === 'login' ? 'active' : ''}`}
              onClick={() => {
                setAuthMode('login');
                setAuthError('');
                setAuthSuccess('');
              }}
            >
              SIGN IN
            </button>
            <button
              type="button"
              className={`auth-tab-btn ${authMode === 'register' ? 'active' : ''}`}
              onClick={() => {
                setAuthMode('register');
                setAuthError('');
                setAuthSuccess('');
              }}
            >
              CITIZEN REGISTER
            </button>
          </div>

          {authError && <div className="auth-alert error">{authError}</div>}
          {authSuccess && <div className="auth-alert success">{authSuccess}</div>}

          {authMode === 'login' ? (
            <form className="auth-form" onSubmit={handleLoginSubmit}>
              <h2>Sign In</h2>

              <div className="form-group">
                <label>Email ID</label>
                <input
                  type="email"
                  placeholder="example@domain.com"
                  value={loginEmail}
                  onChange={(e) => setLoginEmail(e.target.value)}
                  required
                />
              </div>

              <div className="form-group">
                <label>Password</label>
                <input
                  type="password"
                  placeholder="Enter your password"
                  value={loginPassword}
                  onChange={(e) => setLoginPassword(e.target.value)}
                  required
                />
              </div>

              <button type="submit" className="btn-auth-submit" disabled={submitting}>
                {submitting ? 'SIGNING IN...' : 'SIGN IN'}
              </button>
            </form>
          ) : (
            <form className="auth-form" onSubmit={handleRegisterSubmit}>
              <h2>Citizen Registration</h2>
              <p className="auth-subtext">
                Create an account to lodge civic complaints and track repair
                status.
              </p>

              <div className="form-group">
                <label>Full Name</label>
                <input
                  type="text"
                  placeholder="Enter your full name"
                  value={regForm.name}
                  onChange={(e) =>
                    setRegForm({ ...regForm, name: e.target.value })
                  }
                  required
                />
              </div>

              <div className="form-group">
                <label>Email ID</label>
                <input
                  type="email"
                  placeholder="example@domain.com"
                  value={regForm.email}
                  onChange={(e) =>
                    setRegForm({ ...regForm, email: e.target.value })
                  }
                  required
                />
              </div>

              <div className="form-group">
                <label>Contact Number</label>
                <div className="phone-input-wrapper">
                  <span className="country-prefix">+91</span>
                  <input
                    type="tel"
                    maxLength={10}
                    placeholder="Enter 10-digit mobile number"
                    value={regForm.contact}
                    onChange={(e) =>
                      setRegForm({
                        ...regForm,
                        contact: e.target.value.replace(/\D/g, '').slice(0, 10),
                      })
                    }
                    required
                  />
                </div>
              </div>

              <div className="form-group">
                <label>Address</label>
                <input
                  type="text"
                  placeholder="Enter your complete address"
                  value={regForm.address}
                  onChange={(e) =>
                    setRegForm({ ...regForm, address: e.target.value })
                  }
                  required
                />
              </div>

              <div className="form-group">
                <label>Password (Minimum 8 characters)</label>
                <input
                  type="password"
                  minLength={8}
                  placeholder="Enter at least 8 characters"
                  value={regForm.password}
                  onChange={(e) =>
                    setRegForm({ ...regForm, password: e.target.value })
                  }
                  required
                />
              </div>

              <button type="submit" className="btn-auth-submit" disabled={submitting}>
                {submitting ? 'REGISTERING...' : 'REGISTER'}
              </button>
            </form>
          )}
        </div>
      </div>
    </main>
  );
}

export default AuthPage;
