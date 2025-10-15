package rs.ac.uns.ftn.mobileapp.utils;

import rs.ac.uns.ftn.mobileapp.R;

public class AvatarUtils {

    public static int getAvatarDrawable(int avatarId) {
        switch (avatarId) {
            case 0:
                return R.drawable.avatar_1;
            case 1:
                return R.drawable.avatar_2;
            case 2:
                return R.drawable.avatar_3;
            case 3:
                return R.drawable.avatar_4;
            case 4:
                return R.drawable.avatar_5;
            default:
                return R.drawable.avatar_1;
        }
    }
}
