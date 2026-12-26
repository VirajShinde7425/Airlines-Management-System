
import { useState } from "react";
import { Link, useNavigate, useSearchParams } from "react-router-dom";
import api from "../../services/api";

function ResetPassword() {
    const [searchParams] = useSearchParams();
    const navigate = useNavigate();

    const token = searchParams.get("token");

    const [newPassword, setNewPassword] = useState("");
    const [confirmPassword, setConfirmPassword] = useState("");
    const [error, setError] = useState("");
    const [success, setSuccess] = useState("");
    const [loading, setLoading] = useState(false);

    const handleSubmit = async (e) => {
        e.preventDefault();

        setError("");
        setSuccess("");

        if (!token) {
            setError("Invalid password reset link.");
            return;
        }

        if (newPassword.length < 8) {
            setError("Password must contain at least 8 characters.");
            return;
        }

        if (newPassword !== confirmPassword) {
            setError("Passwords do not match.");
            return;
        }

        setLoading(true);

        try {
            const response = await api.post(
                "/auth/reset-password",
                {
                    token,
                    newPassword,
                }
            );

            setSuccess(response.data.message);

            setTimeout(() => {
                navigate("/login", { replace: true });
            }, 2500);

        } catch (err) {
            setError(
                err.response?.data?.message ||
                "Unable to reset password. The link may be invalid or expired."
            );
        } finally {
            setLoading(false);
        }
    };

    return (
        <div className="flex min-h-[80vh] items-center justify-center bg-slate-100 px-4 py-12">
            <div className="w-full max-w-md rounded-2xl bg-white p-8 shadow-xl">

                <h2 className="mb-2 text-center text-3xl font-bold text-blue-900">
                    Reset Password
                </h2>

                <p className="mb-8 text-center text-gray-500">
                    Create a new password for your SkyWings account.
                </p>

                {error && (
                    <p className="mb-5 rounded-lg bg-red-100 p-3 text-sm text-red-700">
                        {error}
                    </p>
                )}

                {success && (
                    <p className="mb-5 rounded-lg border border-green-200 bg-green-50 p-3 text-sm text-green-700">
                        {success}
                    </p>
                )}

                {!token ? (
                    <div className="text-center">
                        <p className="mb-5 text-red-600">
                            This password reset link is invalid.
                        </p>

                        <Link
                            to="/forgot-password"
                            className="font-bold text-blue-900 hover:underline"
                        >
                            Request a new reset link
                        </Link>
                    </div>
                ) : (
                    <form onSubmit={handleSubmit}>

                        <div className="mb-5">
                            <label className="mb-2 block font-semibold text-slate-700">
                                New Password
                            </label>

                            <input
                                type="password"
                                value={newPassword}
                                onChange={(e) => setNewPassword(e.target.value)}
                                placeholder="Enter new password"
                                minLength={8}
                                required
                                className="w-full rounded-xl border border-gray-300 px-4 py-3 outline-none focus:border-blue-700 focus:ring-2 focus:ring-blue-100"
                            />
                        </div>

                        <div className="mb-6">
                            <label className="mb-2 block font-semibold text-slate-700">
                                Confirm New Password
                            </label>

                            <input
                                type="password"
                                value={confirmPassword}
                                onChange={(e) => setConfirmPassword(e.target.value)}
                                placeholder="Confirm new password"
                                minLength={8}
                                required
                                className="w-full rounded-xl border border-gray-300 px-4 py-3 outline-none focus:border-blue-700 focus:ring-2 focus:ring-blue-100"
                            />
                        </div>

                        <button
                            type="submit"
                            disabled={loading || Boolean(success)}
                            className="w-full rounded-xl bg-blue-900 py-3 font-semibold text-white transition hover:bg-blue-700 disabled:cursor-not-allowed disabled:opacity-60"
                        >
                            {loading ? "Updating Password..." : "Reset Password"}
                        </button>

                    </form>
                )}

                <p className="mt-6 text-center text-sm text-gray-600">
                    <Link
                        to="/login"
                        className="font-bold text-blue-900 hover:underline"
                    >
                        Back to Login
                    </Link>
                </p>

            </div>
        </div>
    );
}

export default ResetPassword;
