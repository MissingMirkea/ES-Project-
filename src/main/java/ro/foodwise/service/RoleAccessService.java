package ro.foodwise.service;

import org.springframework.stereotype.Service;
import ro.foodwise.model.AppUser;

@Service
public class RoleAccessService {
    public AppUser.Role currentRole() {
        var authentication = org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null) return null;
        for (AppUser.Role role : AppUser.Role.values()) {
            if (authentication.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_" + role.name()))) return role;
        }
        return null;
    }
    public boolean canReadOffers(AppUser.Role role) { return role == AppUser.Role.ADMIN || role == AppUser.Role.CLIENT || role == AppUser.Role.SHOP_MANAGER; }
    public boolean canManageProducts(AppUser.Role role) { return role == AppUser.Role.ADMIN; }
    public boolean canManageOffers(AppUser.Role role) { return role == AppUser.Role.ADMIN || role == AppUser.Role.SHOP_MANAGER; }

    public void require(boolean allowed, String message) {
        if (!allowed) throw new SecurityException(message);
    }
}
