
import { useState } from "react";
import { Link, useNavigate } from "react-router-dom";
import { registerUser } from "../services/authService";
import "./Login.css";

function Register() {
    const [username, setUsername] = useState("");
    const [email, setEmail] = useState("");
    const [password, setPassword] = useState("");
    const [error, setError] = useState("");
    const [success, setSuccess] = useState("");
    const [loading, setLoading] = useState(false);

    const navigate = useNavigate();

    const handleRegister = async (e) => {
        e.preventDefault();

        setError("");
        setSuccess("");
        setLoading(true);

        try {
            await registerUser({
                username,
                email,
                password
            });

            setSuccess("Account created successfully!");

            setTimeout(() => {
                navigate("/");
            }, 1200);

        } catch (err) {
            console.error("Registration error:", err);

            setError(
                err.response?.data?.message ||
                err.response?.data ||
                "Registration failed. Please try again."
            );
        } finally {
            setLoading(false);
        }
    };

    return (
        <div className="login-container">
            <div className="login-card">

                <div className="login-brand">
                    <div className="brand-icon">E</div>
                    <h1>EaseChat</h1>
                </div>

                <div className="login-heading">
                    <h2>Create account</h2>
                    <p>Join EaseChat and start connecting.</p>
                </div>

                <form onSubmit={handleRegister}>
                    <div className="form-group">
                        <label>Username</label>
                        <input
                            type="text"
                            placeholder="Choose a username"
                            value={username}
                            onChange={(e) => setUsername(e.target.value)}
                            required
                        />
                    </div>

                    <div className="form-group">
                        <label>Email address</label>
                        <input
                            type="email"
                            placeholder="you@example.com"
                            value={email}
                            onChange={(e) => setEmail(e.target.value)}
                            required
                        />
                    </div>

                    <div className="form-group">
                        <label>Password</label>
                        <input
                            type="password"
                            placeholder="Create a password"
                            value={password}
                            onChange={(e) => setPassword(e.target.value)}
                            required
                            minLength={8}
                        />
                    </div>

                    {error && (
                        <p style={{ color: "#ff6b6b", marginBottom: "12px" }}>
                            {String(error)}
                        </p>
                    )}

                    {success && (
                        <p style={{ color: "#4ade80", marginBottom: "12px" }}>
                            {success}
                        </p>
                    )}

                    <button
                        type="submit"
                        className="login-button"
                        disabled={loading}
                    >
                        {loading ? "Creating Account..." : "Create Account"}
                    </button>
                </form>

                <p className="signup-text">
                    Already have an account? <Link to="/">Sign in</Link>
                </p>

            </div>
        </div>
    );
}

export default Register;
