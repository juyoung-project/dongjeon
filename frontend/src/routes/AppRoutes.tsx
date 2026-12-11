import { Navigate, Route, Routes } from "react-router-dom";
import { PublicRoute } from "@/routes/PublicRoute";
import { RequireAuth } from "@/routes/RequireAuth";
import { RequireRole } from "@/routes/RequireRole";
import { OwnerLayoutOutlet, OwnerStoreOutlet } from "@/routes/OwnerStoreOutlet";
import { LoginPage } from "@/features/auth/pages/LoginPage";
import { SignupPage } from "@/features/auth/pages/SignupPage";
import { OAuthCallbackPage } from "@/features/auth/pages/OAuthCallbackPage";
import { HomePage } from "@/features/home/pages/HomePage";
import { LeafletDetailPage } from "@/features/leaflets/pages/LeafletDetailPage";
import { SavedLeafletsPage } from "@/features/leaflets/pages/SavedLeafletsPage";
import { OwnerLeafletsPage } from "@/features/owner/pages/OwnerLeafletsPage";
import { LeafletUploadPage } from "@/features/owner/pages/LeafletUploadPage";
import { LeafletEditPage } from "@/features/owner/pages/LeafletEditPage";
import { StoreEditPage } from "@/features/owner/pages/StoreEditPage";
import { StoreRegisterPage } from "@/features/owner/pages/StoreRegisterPage";
import { AdminDashboardPage } from "@/features/admin/pages/AdminDashboardPage";
import { CategorySettingPage } from "@/features/admin/pages/CategorySettingPage";
import { IssueManagePage } from "@/features/admin/pages/IssueManagePage";
import { RegionSettingPage } from "@/features/admin/pages/RegionSettingPage";
import { LeafletReviewPage } from "@/features/admin/pages/LeafletReviewPage";
import { StoreManagePage } from "@/features/admin/pages/StoreManagePage";
import { StoreSuggestionPage } from "@/features/admin/pages/StoreSuggestionPage";
import { ROUTES } from "@/lib/constants";

export function AppRoutes() {
  return (
    <Routes>
      <Route path={ROUTES.home} element={<HomePage />} />

      <Route path={ROUTES.leafletDetail} element={<LeafletDetailPage />} />

      <Route element={<PublicRoute />}>
        <Route path={ROUTES.login} element={<LoginPage />} />
        <Route path={ROUTES.signup} element={<SignupPage />} />
      </Route>

      {/* 로그인 여부와 관계없이 열린다. 백엔드가 소셜 로그인 결과를 이 주소로 돌려보낸다. */}
      <Route path={ROUTES.oauthCallback} element={<OAuthCallbackPage />} />

      <Route element={<RequireAuth />}>
        <Route path={ROUTES.saved} element={<SavedLeafletsPage />} />
        {/* 일반 회원은 가게를 등록해야 사장님이 된다. 사장님 화면과 가게 등록 화면은 역할에 맞는 쪽으로 서로 보낸다. */}
        <Route
          element={<RequireRole roles={["MERCHANT", "ADMIN"]} redirectTo={ROUTES.ownerStoreNew} />}
        >
          <Route element={<OwnerStoreOutlet />}>
            <Route element={<OwnerLayoutOutlet />}>
              <Route path={ROUTES.owner} element={<OwnerLeafletsPage />} />
              <Route path={ROUTES.ownerStore} element={<StoreEditPage />} />
            </Route>
            {/* 전단 작성·수정은 사장님 머리글 대신 돌아가기 머리글을 쓴다. */}
            <Route path={ROUTES.ownerLeafletNew} element={<LeafletUploadPage />} />
            <Route path={ROUTES.ownerLeafletEdit} element={<LeafletEditPage />} />
          </Route>
        </Route>
        {/* 사장님은 가게를 더 등록한다. 관리자는 가게를 등록하지 않는다. */}
        <Route element={<RequireRole roles={["USER", "MERCHANT"]} redirectTo={ROUTES.owner} />}>
          <Route path={ROUTES.ownerStoreNew} element={<StoreRegisterPage />} />
        </Route>
        <Route element={<RequireRole roles={["ADMIN"]} />}>
          <Route path={ROUTES.admin} element={<AdminDashboardPage />} />
          <Route path={ROUTES.adminReviews} element={<LeafletReviewPage />} />
          <Route path={ROUTES.adminIssues} element={<IssueManagePage />} />
          <Route path={ROUTES.adminSuggestions} element={<StoreSuggestionPage />} />
          <Route path={ROUTES.adminStores} element={<StoreManagePage />} />
          <Route path={ROUTES.adminRegions} element={<RegionSettingPage />} />
          <Route path={ROUTES.adminCategories} element={<CategorySettingPage />} />
        </Route>
      </Route>

      <Route path="*" element={<Navigate to={ROUTES.home} replace />} />
    </Routes>
  );
}
